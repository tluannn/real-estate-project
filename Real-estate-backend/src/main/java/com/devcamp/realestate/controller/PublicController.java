package com.devcamp.realestate.controller;

import com.devcamp.realestate.dto.*;
import com.devcamp.realestate.entity.*;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.*;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.security.Role;
import com.devcamp.realestate.service.ListingService;
import com.devcamp.realestate.service.OrderService;
import com.devcamp.realestate.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import java.util.List;
import java.util.Map;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Trang khách hàng")
public class PublicController {

    private final ListingService listings;
    private final OrderService orders;
    private final StatsService stats;
    private final ProvinceRepository provinces;
    private final DistrictRepository districts;
    private final WardRepository wards;
    private final ProjectRepository projects;

    public PublicController(ListingService listings, OrderService orders, StatsService stats, ProvinceRepository provinces,
                            DistrictRepository districts, WardRepository wards, ProjectRepository projects) {
        this.listings = listings;
        this.orders = orders;
        this.stats = stats;
        this.provinces = provinces;
        this.districts = districts;
        this.wards = wards;
        this.projects = projects;
    }

    @GetMapping("/realestates")
    @Operation(summary = "Danh mục tin: lọc, sắp xếp, phân trang",
            description = "sort: newest, price_asc, price_desc, acreage_desc, view_desc. "
                    + "request = 3 hoặc 4 thì minPrice/maxPrice áp dụng cho giá thuê.")
    public PageResponse<ListingCard> search(@ParameterObject @ModelAttribute ListingFilter filter,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "12") int size) {
        return listings.search(filter, page, size);
    }

    @GetMapping("/realestates/{id}")
    @Operation(summary = "Chi tiết tin, mỗi lần gọi tăng một lượt xem")
    public ListingCard detail(@PathVariable Integer id) {
        return listings.view(id);
    }

    @GetMapping("/realestates/{id}/similar")
    @Operation(summary = "Tin tương tự: cùng dự án trước, cùng quận sau")
    public List<ListingCard> similar(@PathVariable Integer id, @RequestParam(defaultValue = "4") int limit) {
        return listings.similar(id, limit);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Đặt lịch xem, đặt mua hoặc đặt thuê")
    public Map<String, Object> order(@Validated(OrderRequest.Create.class) @RequestBody OrderRequest req, @AuthenticationPrincipal CurrentUser user) {
        Integer customerId = user != null && user.role() == Role.CUSTOMER ? user.id() : null;
        return Map.of("id", orders.place(req, customerId).getId());
    }

    @GetMapping("/stats")
    @Operation(summary = "Số tin theo nhu cầu, dự án, quận")
    public Map<String, Object> stats() {
        return stats.forHome();
    }

    @GetMapping("/provinces")
    public List<Province> provinces() {
        return provinces.findAll(Sort.by("id"));
    }

    @GetMapping("/districts")
    public List<District> districts(@RequestParam Integer provinceId) {
        return districts.findAll((r, q, cb) -> cb.equal(r.get("provinceId"), provinceId), Sort.by("name"));
    }

    @GetMapping("/wards")
    public List<Ward> wards(@RequestParam Integer districtId) {
        return wards.findAll((r, q, cb) -> cb.equal(r.get("districtId"), districtId), Sort.by("name"));
    }

    @GetMapping("/projects")
    public List<Project> projects() {
        return projects.findAll(Sort.by("name"));
    }

    @GetMapping("/projects/{id}")
    public Project project(@PathVariable Integer id) {
        return projects.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy dự án"));
    }
}
