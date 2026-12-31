package com.devcamp.realestate.service;

import com.devcamp.realestate.entity.BaseEntity;
import com.devcamp.realestate.entity.District;
import com.devcamp.realestate.entity.Project;
import com.devcamp.realestate.repository.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/** Số liệu cho trang chủ khách hàng và Dashboard quản trị. */
@Service
public class StatsService {

    public record Item(Integer id, String name, long count) {
    }

    private final RealEstateRepository realEstates;
    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final ProjectRepository projects;
    private final DistrictRepository districts;

    public StatsService(RealEstateRepository realEstates, OrderRepository orders, CustomerRepository customers,
                        ProjectRepository projects, DistrictRepository districts) {
        this.realEstates = realEstates;
        this.orders = orders;
        this.customers = customers;
        this.projects = projects;
        this.districts = districts;
    }

    public Map<String, Object> forHome() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("byRequest", toMap(realEstates.countByRequest()));
        m.put("baths", realEstates.publishedBaths());
        m.put("legalCodes", realEstates.publishedLegalCodes());
        m.put("projects", topProjects(10));
        m.put("districts", topDistricts(8));
        return m;
    }

    public Map<String, Object> forDashboard() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("listings", realEstates.count());
        m.put("customers", customers.count());
        m.put("projects", projects.count());
        m.put("orders", orders.count());
        m.put("listingsByStatus", toMap(realEstates.countByStatus()));
        m.put("listingsByRequest", toMap(realEstates.countByRequest()));
        m.put("ordersByStatus", toMap(orders.countByStatus()));
        m.put("topProjects", topProjects(10));
        List<Map<String, Object>> months = new ArrayList<>();
        for (Object[] row : realEstates.countByMonth(PageRequest.of(0, 12))) {
            months.add(Map.of("month", String.format("%02d/%d", ((Number) row[1]).intValue(), ((Number) row[0]).intValue()),
                    "count", row[2]));
        }
        Collections.reverse(months);
        m.put("listingsByMonth", months);
        return m;
    }

    private List<Item> topProjects(int limit) {
        return named(realEstates.countByProject(PageRequest.of(0, limit)), projects, Project::getName);
    }

    private List<Item> topDistricts(int limit) {
        return named(realEstates.countByDistrict(PageRequest.of(0, limit)), districts, (District d) -> d.getName());
    }

    private static <E extends BaseEntity> List<Item> named(List<Object[]> rows, BaseRepository<E> repo, Function<E, String> name) {
        Map<Integer, String> names = repo.findAllById(rows.stream().map(r -> (Integer) r[0]).toList()).stream()
                .collect(Collectors.toMap(BaseEntity::getId, name));
        return rows.stream().filter(r -> names.containsKey((Integer) r[0]))
                .map(r -> new Item((Integer) r[0], names.get((Integer) r[0]), (Long) r[1])).toList();
    }

    private static Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> m = new LinkedHashMap<>();
        rows.forEach(r -> m.put(String.valueOf(r[0]), (Long) r[1]));
        return m;
    }
}
