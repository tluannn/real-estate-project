package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.ListingCard;
import com.devcamp.realestate.entity.*;
import com.devcamp.realestate.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Ghép tên tỉnh, quận, dự án... vào tin. Mỗi bảng chỉ truy vấn một lần cho cả trang để tránh lỗi N+1. */
@Component
public class ListingMapper {

    private static final Map<Integer, String> TYPE_NAMES = Map.of(
            0, "Đất", 1, "Nhà ở", 2, "Căn hộ", 3, "Văn phòng, mặt bằng", 4, "Mặt bằng kinh doanh", 5, "Phòng trọ");

    private final ProvinceRepository provinces;
    private final DistrictRepository districts;
    private final WardRepository wards;
    private final StreetRepository streets;
    private final ProjectRepository projects;

    public ListingMapper(ProvinceRepository provinces, DistrictRepository districts, WardRepository wards,
                         StreetRepository streets, ProjectRepository projects) {
        this.provinces = provinces;
        this.districts = districts;
        this.wards = wards;
        this.streets = streets;
        this.projects = projects;
    }

    public List<ListingCard> toCards(List<RealEstate> list) {
        Map<Integer, Province> pv = load(provinces, list, RealEstate::getProvinceId);
        Map<Integer, District> dt = load(districts, list, RealEstate::getDistrictId);
        Map<Integer, Ward> wd = load(wards, list, RealEstate::getWardsId);
        Map<Integer, Street> st = load(streets, list, RealEstate::getStreetId);
        Map<Integer, Project> pj = load(projects, list, RealEstate::getProjectId);
        return list.stream().map(r -> toCard(r,
                find(pv, r.getProvinceId()), find(dt, r.getDistrictId()), find(wd, r.getWardsId()),
                find(st, r.getStreetId()), find(pj, r.getProjectId()))).toList();
    }

    public ListingCard toCard(RealEstate r) {
        return toCards(List.of(r)).get(0);
    }

    private ListingCard toCard(RealEstate r, Province pv, District dt, Ward wd, Street st, Project pj) {
        Double lat = r.getLat() != null ? r.getLat() : pj != null ? pj.getLat() : null;
        Double lng = r.getLng() != null ? r.getLng() : pj != null ? pj.getLng() : null;
        boolean hasPoint = lat != null && lng != null && lat != 0 && lng != 0;
        return new ListingCard(r.getId(), titleOf(r, pj), r.getType(), r.getRequest(), r.getAddress(),
                pv == null ? null : pv.getName(),
                dt == null ? null : withPrefix(dt.getPrefix(), dt.getName()),
                wd == null ? null : withPrefix(wd.getPrefix(), wd.getName()),
                st == null ? null : withPrefix(st.getPrefix(), st.getName()),
                pj == null ? null : pj.getId(), pj == null ? null : pj.getName(),
                r.getPrice(), r.getPriceRent(), r.getAcreage(), r.getWallArea(),
                r.getBedroom(), r.getBath(), r.getBalcony(), r.getDirection(), r.getFurnitureType(),
                r.getTotalFloors(), r.getNumberFloors(), r.getLegalDoc(),
                r.getDescription(), r.getPhoto(), r.getViewNum(), r.getStatus(),
                hasPoint ? lat : null, hasPoint ? lng : null, r.getDateCreate(),
                r.getProvinceId(), r.getDistrictId(), r.getWardsId());
    }

    /** Hầu hết tin trong dữ liệu gốc không có tiêu đề, nên ghép tiêu đề từ thông số. */
    public static String titleOf(RealEstate r, Project pj) {
        if (r.getTitle() != null && !r.getTitle().isBlank()) {
            return r.getTitle();
        }
        StringBuilder sb = new StringBuilder(TYPE_NAMES.getOrDefault(r.getType() == null ? -1 : r.getType(), "Bất động sản"));
        if (r.getBedroom() != null && r.getBedroom() > 0) {
            sb.append(' ').append(r.getBedroom()).append(" phòng ngủ");
        }
        if (pj != null) {
            sb.append(' ').append(pj.getName());
        }
        if (r.getAcreage() != null && r.getAcreage().compareTo(BigDecimal.ZERO) > 0) {
            sb.append(", ").append(r.getAcreage().stripTrailingZeros().toPlainString().replace('.', ',')).append(" m²");
        }
        return sb.toString();
    }

    /** "Quận" + "Bình Tân" thành "Quận Bình Tân"; "Quận" + "Quận 2" giữ nguyên "Quận 2". */
    private static String withPrefix(String prefix, String name) {
        if (prefix == null || prefix.isBlank() || name == null || name.toLowerCase().startsWith(prefix.toLowerCase())) {
            return name;
        }
        return prefix + " " + name;
    }

    private static <E extends BaseEntity> Map<Integer, E> load(BaseRepository<E> repo, List<RealEstate> list,
                                                               Function<RealEstate, Integer> key) {
        List<Integer> ids = list.stream().map(key).filter(Objects::nonNull).distinct().toList();
        return ids.isEmpty() ? Map.of()
                : repo.findAllById(ids).stream().collect(Collectors.toMap(BaseEntity::getId, Function.identity()));
    }

    private static <E> E find(Map<Integer, E> map, Integer id) {
        return id == null ? null : map.get(id);
    }
}
