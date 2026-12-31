package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.*;
import com.devcamp.realestate.entity.*;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/** Nghiệp vụ tin bất động sản phía khách hàng: tìm kiếm, xem chi tiết, đăng tin. */
@Service
public class ListingService {

    public static final int PENDING = 0;
    public static final int PUBLISHED = 1;
    public static final int SOLD = 3;
    public static final int HIDDEN = 4;
    private static final Set<Integer> REQUESTS = Set.of(0, 2, 3, 4);
    private static final int MAX_SIZE = 60;

    private final RealEstateRepository realEstates;
    private final ListingMapper mapper;
    private final DistrictRepository districts;
    private final WardRepository wards;
    private final ProjectRepository projects;

    public ListingService(RealEstateRepository realEstates, ListingMapper mapper, DistrictRepository districts,
                          WardRepository wards, ProjectRepository projects) {
        this.realEstates = realEstates;
        this.mapper = mapper;
        this.districts = districts;
        this.wards = wards;
        this.projects = projects;
    }

    public PageResponse<ListingCard> search(ListingFilter f, int page, int size) {
        if ((f.minPrice() != null && f.minPrice() < 0) || (f.maxPrice() != null && f.maxPrice() < 0)) {
            throw ApiException.badRequest("Giá không được âm");
        }
        if (f.minPrice() != null && f.maxPrice() != null && f.minPrice() > f.maxPrice()) {
            throw ApiException.badRequest("Giá tối thiểu không được lớn hơn giá tối đa");
        }
        if ((f.bath() != null && f.bath() <= 0) || (f.legalDoc() != null && f.legalDoc() <= 0)) {
            throw ApiException.badRequest("Số WC và mã pháp lý phải là số dương");
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE));
        Page<RealEstate> result = realEstates.findAll(toSpec(f), pageable);
        return PageResponse.of(result, mapper::toCards);
    }

    public ListingCard view(Integer id) {
        RealEstate r = realEstates.findByIdAndStatus(id, PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Tin này không tồn tại hoặc đã ngừng hiển thị"));
        realEstates.increaseView(id);
        r.setViewNum((r.getViewNum() == null ? 0 : r.getViewNum()) + 1);
        return mapper.toCard(r);
    }

    public List<ListingCard> similar(Integer id, int limit) {
        RealEstate r = realEstates.findByIdAndStatus(id, PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Tin này không tồn tại hoặc đã ngừng hiển thị"));
        return mapper.toCards(realEstates.findSimilar(id, r.getRequest(), r.getProjectId(), r.getDistrictId(),
                PageRequest.of(0, Math.min(Math.max(limit, 1), 12))));
    }

    public List<ListingCard> mine(Integer customerId) {
        return mapper.toCards(realEstates.findByCustomerIdOrderByIdDesc(customerId));
    }

    public ListingCard myListing(Integer id, Integer customerId) {
        return mapper.toCard(owned(id, customerId));
    }

    /** Tin khách đăng luôn ở trạng thái chờ duyệt; create_by chỉ dành cho nhân viên. */
    public ListingCard create(ListingRequest req, Integer customerId) {
        RealEstate r = new RealEstate();
        r.setCustomerId(customerId);
        return apply(r, req);
    }

    /** Sửa tin thì phải duyệt lại, tránh sửa nội dung sau khi đã được duyệt. */
    public ListingCard update(Integer id, ListingRequest req, Integer customerId) {
        RealEstate r = owned(id, customerId);
        if (r.getStatus() == SOLD) {
            throw ApiException.conflict("Tin đã giao dịch, không sửa được nữa");
        }
        return apply(r, req);
    }

    /** Khách không xoá hẳn tin, chỉ ẩn đi để giữ lịch sử đơn đặt. */
    public void hide(Integer id, Integer customerId) {
        RealEstate r = owned(id, customerId);
        if (r.getStatus() == SOLD) {
            throw ApiException.conflict("Tin đã giao dịch, không ẩn được nữa");
        }
        r.setStatus(HIDDEN);
        realEstates.save(r);
    }

    private RealEstate owned(Integer id, Integer customerId) {
        return realEstates.findById(id)
                .filter(r -> customerId.equals(r.getCustomerId()))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy tin của bạn"));
    }

    private ListingCard apply(RealEstate r, ListingRequest q) {
        validate(q);
        r.setTitle(q.title().trim());
        r.setType(q.type());
        r.setRequest(q.request());
        r.setProvinceId(q.provinceId());
        r.setDistrictId(q.districtId());
        r.setWardsId(q.wardsId());
        r.setProjectId(q.projectId());
        r.setAddress(q.address().trim());
        r.setPrice(q.price());
        r.setPriceRent(q.priceRent());
        r.setAcreage(q.acreage());
        r.setDirection(q.direction());
        r.setBedroom(q.bedroom());
        r.setBath(q.bath());
        r.setFurnitureType(q.furnitureType());
        r.setDescription(q.description());
        r.setPhoto(q.photo() == null ? "" : q.photo());
        r.setStatus(PENDING);
        return mapper.toCard(realEstates.save(r));
    }

    private void validate(ListingRequest q) {
        if (!REQUESTS.contains(q.request())) {
            throw ApiException.badRequest("Nhu cầu không hợp lệ");
        }
        boolean rent = q.request() == 3 || q.request() == 4;
        long amount = rent ? (q.priceRent() == null ? 0 : q.priceRent()) : (q.price() == null ? 0 : q.price());
        if (amount <= 0) {
            throw ApiException.badRequest(rent ? "Vui lòng nhập giá thuê" : "Vui lòng nhập giá bán");
        }
        District d = districts.findById(q.districtId()).orElseThrow(() -> ApiException.badRequest("Quận/huyện không tồn tại"));
        if (!q.provinceId().equals(d.getProvinceId())) {
            throw ApiException.badRequest("Quận/huyện không thuộc tỉnh/thành đã chọn");
        }
        if (q.wardsId() != null && wards.findById(q.wardsId())
                .filter(w -> q.districtId().equals(w.getDistrictId())).isEmpty()) {
            throw ApiException.badRequest("Phường/xã không thuộc quận/huyện đã chọn");
        }
        if (q.projectId() != null && !projects.existsById(q.projectId())) {
            throw ApiException.badRequest("Dự án không tồn tại");
        }
    }

    private static final List<String> VOWELS = List.of(
            "aàáạảãâầấậẩẫăằắặẳẵ", "eèéẹẻẽêềếệểễ", "iìíịỉĩ",
            "oòóọỏõôồốộổỗơờớợởỡ", "uùúụủũưừứựửữ", "yỳýỵỷỹ");

    private static Predicate matches(CriteriaBuilder cb, Expression<String> text, String like) {
        Expression<String> value = cb.function("replace", String.class, cb.lower(text), cb.literal("đ"), cb.literal("d"));
        // Chỉ chuẩn hoá các nguyên âm có trong từ khoá, kể cả khi CSDL phân biệt dấu.
        for (String group : VOWELS) {
            String base = group.substring(0, 1);
            if (like.contains(base)) {
                value = cb.function("regexp_replace", String.class, value, cb.literal("[" + group + "]"), cb.literal(base));
            }
        }
        return cb.like(value, like, '!');
    }

    private Specification<RealEstate> toSpec(ListingFilter f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("status"), PUBLISHED));
            if (f.keyword() != null && !f.keyword().isBlank()) {
                String keyword = java.text.Normalizer.normalize(f.keyword(), java.text.Normalizer.Form.NFD)
                        .replaceAll("\\p{M}+", "");
                String like = CrudService.likePattern(keyword).replace('đ', 'd');
                Subquery<Integer> byProject = query.subquery(Integer.class);
                Root<Project> pj = byProject.from(Project.class);
                byProject.select(pj.get("id")).where(matches(cb, pj.get("name"), like));
                Subquery<Integer> byDistrict = query.subquery(Integer.class);
                Root<District> dt = byDistrict.from(District.class);
                byDistrict.select(dt.get("id")).where(matches(cb, dt.get("name"), like));
                Subquery<Integer> byWard = query.subquery(Integer.class);
                Root<Ward> wd = byWard.from(Ward.class);
                byWard.select(wd.get("id")).where(matches(cb, wd.get("name"), like));
                Subquery<Integer> byStreet = query.subquery(Integer.class);
                Root<Street> st = byStreet.from(Street.class);
                byStreet.select(st.get("id")).where(matches(cb, st.get("name"), like));
                p.add(cb.or(
                        matches(cb, root.get("title"), like),
                        matches(cb, root.get("address"), like),
                        matches(cb, root.get("description"), like),
                        root.get("projectId").in(byProject),
                        root.get("districtId").in(byDistrict),
                        root.get("wardsId").in(byWard),
                        root.get("streetId").in(byStreet)));
            }
            equal(p, cb, root, "type", f.type());
            equal(p, cb, root, "request", f.request());
            equal(p, cb, root, "provinceId", f.provinceId());
            equal(p, cb, root, "districtId", f.districtId());
            equal(p, cb, root, "projectId", f.projectId());
            equal(p, cb, root, "direction", f.direction());
            equal(p, cb, root, "bath", f.bath());
            equal(p, cb, root, "legalDoc", f.legalDoc());
            if (f.bedroom() != null) {
                // 4 nghĩa là "từ 4 phòng ngủ trở lên"
                p.add(f.bedroom() >= 4 ? cb.ge(root.<Integer>get("bedroom"), 4) : cb.equal(root.get("bedroom"), f.bedroom()));
            }
            Expression<Long> money = moneyOf(f, root, cb);
            if (f.minPrice() != null) {
                p.add(cb.ge(money, Math.max(1L, f.minPrice())));
            }
            if (f.maxPrice() != null) {
                p.add(cb.le(money, f.maxPrice()));
                p.add(cb.gt(money, 0L)); // giá 0 nghĩa là thoả thuận, không tính là rẻ
            }
            if (f.minAcreage() != null) {
                p.add(cb.ge(root.get("acreage"), f.minAcreage()));
            }
            if (f.maxAcreage() != null) {
                p.add(cb.le(root.get("acreage"), f.maxAcreage()));
                p.add(cb.gt(root.get("acreage"), 0));
            }
            if (query.getResultType() != Long.class) {
                query.orderBy(orders(f, root, cb, money));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    /** Tin thuê lọc theo giá thuê, tin bán lọc theo giá bán; không chọn nhu cầu thì tự chọn theo từng tin. */
    private static Expression<Long> moneyOf(ListingFilter f, Root<RealEstate> root, CriteriaBuilder cb) {
        if (f.request() != null) {
            boolean rent = f.request() == 3 || f.request() == 4;
            return root.get(rent ? "priceRent" : "price");
        }
        return cb.<Long>selectCase()
                .when(cb.or(cb.equal(root.get("request"), 3), cb.equal(root.get("request"), 4)),
                        root.<Long>get("priceRent"))
                .otherwise(root.get("price"));
    }

    private static List<jakarta.persistence.criteria.Order> orders(ListingFilter f, Root<RealEstate> root,
                                                                   CriteriaBuilder cb, Expression<Long> money) {
        List<jakarta.persistence.criteria.Order> o = new ArrayList<>();
        String sort = f.sort() == null ? "newest" : f.sort();
        if (sort.startsWith("price")) {
            // Tin thoả thuận (giá trống hoặc 0) luôn xếp cuối
            o.add(cb.asc(cb.<Integer>selectCase().when(cb.gt(money, 0L), 0).otherwise(1)));
        }
        switch (sort) {
            case "newest" -> o.add(cb.desc(root.get("dateCreate")));
            case "price_asc" -> o.add(cb.asc(money));
            case "price_desc" -> o.add(cb.desc(money));
            case "acreage_desc" -> o.add(cb.desc(root.get("acreage")));
            case "view_desc" -> o.add(cb.desc(root.get("viewNum")));
            default -> throw ApiException.badRequest("Kiểu sắp xếp không hợp lệ");
        }
        o.add(cb.desc(root.get("id")));
        return o;
    }

    private static void equal(List<Predicate> p, CriteriaBuilder cb, Root<RealEstate> root, String field, Object value) {
        if (value != null) {
            p.add(cb.equal(root.get(field), value));
        }
    }
}
