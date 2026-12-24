package com.devcamp.realestate.service;

import com.devcamp.realestate.entity.*;
import com.devcamp.realestate.exception.ApiException;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Database gốc không có khoá ngoại, nên phải tự kiểm tra trước khi xoá:
 * không cho xoá một dòng khi bảng khác còn trỏ tới nó.
 */
@Component
public class ReferenceGuard {

    private record Ref(String entity, String field, String label) {
    }

    private static final Map<Class<?>, List<Ref>> REFS = Map.ofEntries(
            Map.entry(Province.class, List.of(
                    new Ref("District", "provinceId", "quận/huyện"),
                    new Ref("Project", "provinceId", "dự án"),
                    new Ref("RealEstate", "provinceId", "tin bất động sản"))),
            Map.entry(District.class, List.of(
                    new Ref("Ward", "districtId", "phường/xã"),
                    new Ref("Street", "districtId", "đường/phố"),
                    new Ref("Project", "districtId", "dự án"),
                    new Ref("RealEstate", "districtId", "tin bất động sản"))),
            Map.entry(Ward.class, List.of(
                    new Ref("Project", "wardId", "dự án"),
                    new Ref("RealEstate", "wardsId", "tin bất động sản"))),
            Map.entry(Street.class, List.of(
                    new Ref("Project", "streetId", "dự án"),
                    new Ref("RealEstate", "streetId", "tin bất động sản"))),
            Map.entry(Project.class, List.of(
                    new Ref("MasterLayout", "projectId", "mặt bằng"),
                    new Ref("RealEstate", "projectId", "tin bất động sản"))),
            Map.entry(Investor.class, List.of(new Ref("Project", "investor", "dự án"))),
            Map.entry(ConstructionContractor.class, List.of(new Ref("Project", "constructionContractor", "dự án"))),
            Map.entry(DesignUnit.class, List.of(new Ref("Project", "designUnit", "dự án"))),
            Map.entry(Customer.class, List.of(
                    new Ref("RealEstate", "customerId", "tin bất động sản"),
                    new Ref("PropertyOrder", "customerId", "đơn đặt hàng"))),
            Map.entry(Employee.class, List.of(new Ref("PropertyOrder", "handledBy", "đơn đặt hàng"))),
            Map.entry(RealEstate.class, List.of(new Ref("PropertyOrder", "realestateId", "đơn đặt hàng"))));

    private final EntityManager entityManager;

    public ReferenceGuard(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void check(Class<?> type, Integer id) {
        for (Ref ref : REFS.getOrDefault(type, List.of())) {
            long count = entityManager
                    .createQuery("select count(e) from " + ref.entity() + " e where e." + ref.field() + " = :id", Long.class)
                    .setParameter("id", id)
                    .getSingleResult();
            if (count > 0) {
                throw ApiException.conflict("Không xoá được: còn " + count + " " + ref.label() + " đang dùng mục này");
            }
        }
    }
}
