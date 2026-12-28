package com.devcamp.realestate.controller;

import com.devcamp.realestate.dto.PageResponse;
import com.devcamp.realestate.entity.BaseEntity;
import com.devcamp.realestate.service.CrudService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Sáu API chuẩn cho mỗi bảng. Controller con chỉ cần khai báo đường dẫn. */
public abstract class CrudController<T extends BaseEntity> {

    protected final CrudService<T> service;

    protected CrudController(CrudService<T> service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Danh sách có phân trang, tìm kiếm, lọc",
            description = "Ngoài các tham số dưới đây có thể lọc theo tên trường bất kỳ, ví dụ ?provinceId=1")
    public PageResponse<T> list(@RequestParam(required = false) String q,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size,
                                @RequestParam(required = false) String sort,
                                @Parameter(hidden = true) @RequestParam Map<String, String> params) {
        Map<String, String> filters = new HashMap<>(params);
        filters.keySet().removeAll(List.of("q", "page", "size", "sort"));
        return PageResponse.of(service.search(q, page, size, sort, filters));
    }

    @GetMapping("/by-ids")
    @Operation(summary = "Lấy nhiều dòng theo danh sách mã")
    public List<T> byIds(@RequestParam List<Integer> ids) {
        return service.findByIds(ids);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem một dòng")
    public T get(@PathVariable Integer id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Thêm mới")
    public T create(@RequestBody JsonNode body) {
        return service.create(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Sửa", description = "Chỉ các trường có trong JSON bị thay đổi")
    public T update(@PathVariable Integer id, @RequestBody JsonNode body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Xoá theo quyền tài khoản")
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}
