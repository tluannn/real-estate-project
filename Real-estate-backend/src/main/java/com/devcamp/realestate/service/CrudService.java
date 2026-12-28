package com.devcamp.realestate.service;

import com.devcamp.realestate.entity.BaseEntity;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.BaseRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.EntityType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * Nghiệp vụ thêm, đọc, sửa, xoá dùng chung cho mọi bảng.
 * Bảng nào có luật riêng thì kế thừa và ghi đè beforeSave.
 */
public class CrudService<T extends BaseEntity> {

    private static final int MAX_SIZE = 100;
    /** Không cho tìm hay lọc theo các cột này, kể cả với quản trị viên. */
    private static final Set<String> HIDDEN = Set.of("password", "profile");

    private final Class<T> type;
    protected final BaseRepository<T> repository;
    private final CrudSupport support;

    public CrudService(Class<T> type, BaseRepository<T> repository, CrudSupport support) {
        this.type = type;
        this.repository = repository;
        this.support = support;
    }

    /**
     * @param q       từ khoá, tìm trong mọi cột chữ
     * @param sort    dạng "tenTruong,asc" hoặc "tenTruong,desc"
     * @param filters lọc bằng đúng giá trị, ví dụ provinceId=1
     */
    public Page<T> search(String q, int page, int size, String sort, Map<String, String> filters) {
        EntityType<T> model = support.entityManager().getMetamodel().entity(type);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE), parseSort(sort, model));
        Specification<T> spec = (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = likePattern(q);
                List<Predicate> any = new ArrayList<>();
                for (Attribute<? super T, ?> a : model.getAttributes()) {
                    if (a.getJavaType() == String.class && !HIDDEN.contains(a.getName())) {
                        any.add(cb.like(cb.lower(root.get(a.getName())), like, '!'));
                    }
                }
                if (q.trim().matches("\\d{1,9}")) {
                    any.add(cb.equal(root.get("id"), Integer.valueOf(q.trim())));
                }
                all.add(cb.or(any.toArray(new Predicate[0])));
            }
            filters.forEach((name, value) -> {
                if (value.isBlank() || HIDDEN.contains(name) || !hasAttribute(model, name)) {
                    return;
                }
                Class<?> javaType = model.getAttribute(name).getJavaType();
                try {
                    all.add(cb.equal(root.get(name), support.objectMapper().convertValue(value, javaType)));
                } catch (IllegalArgumentException e) {
                    throw ApiException.badRequest("Giá trị lọc của " + name + " không hợp lệ");
                }
            });
            return cb.and(all.toArray(new Predicate[0]));
        };
        return repository.findAll(spec, pageable);
    }

    public List<T> findByIds(List<Integer> ids) {
        return repository.findAllById(ids.stream().distinct().limit(MAX_SIZE).toList());
    }

    public T get(Integer id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy dữ liệu có mã " + id));
    }

    public T create(JsonNode body) {
        try {
            T entity = support.objectMapper().treeToValue(withoutId(body), type);
            return save(entity, null);
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("Dữ liệu gửi lên sai định dạng");
        }
    }

    /** Chỉ ghi đè các trường có trong JSON gửi lên, các trường còn lại giữ nguyên. */
    public T update(Integer id, JsonNode body) {
        T entity = get(id);
        String oldPassword = currentPassword(entity);
        try {
            support.objectMapper().readerForUpdating(entity).readValue(withoutId(body));
        } catch (java.io.IOException e) {
            throw ApiException.badRequest("Dữ liệu gửi lên sai định dạng");
        }
        return save(entity, oldPassword);
    }

    public void delete(Integer id) {
        T entity = get(id);
        beforeDelete(entity);
        support.referenceGuard().check(type, id);
        repository.delete(entity);
    }

    protected void beforeDelete(T entity) {
    }

    private T save(T entity, String oldPassword) {
        beforeSave(entity, oldPassword);
        Set<ConstraintViolation<T>> errors = support.validator().validate(entity);
        if (!errors.isEmpty()) {
            throw new ConstraintViolationException(errors);
        }
        return repository.save(entity);
    }

    /** Điểm mở rộng, chạy trước khi kiểm tra và lưu. */
    protected void beforeSave(T entity, String oldPassword) {
    }

    /** Bảng có mật khẩu thì trả về mã băm hiện tại. */
    protected String currentPassword(T entity) {
        return null;
    }

    private static JsonNode withoutId(JsonNode body) {
        if (!(body instanceof ObjectNode object)) {
            throw ApiException.badRequest("Dữ liệu gửi lên phải là một đối tượng JSON");
        }
        ObjectNode copy = object.deepCopy();
        copy.remove("id");
        return copy;
    }

    private Sort parseSort(String sort, EntityType<T> model) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "id");
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (HIDDEN.contains(field) || !hasAttribute(model, field)) {
            throw ApiException.badRequest("Không sắp xếp được theo " + field);
        }
        boolean desc = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc");
        Sort result = Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, field);
        return field.equals("id") ? result : result.and(Sort.by("id"));
    }

    private static boolean hasAttribute(EntityType<?> model, String name) {
        return model.getAttributes().stream().anyMatch(a -> !a.isAssociation() && a.getName().equals(name));
    }

    /** Ký tự % và _ do người dùng gõ được hiểu là chữ thường, không phải ký tự đại diện. */
    static String likePattern(String text) {
        String escaped = text.trim().toLowerCase().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
