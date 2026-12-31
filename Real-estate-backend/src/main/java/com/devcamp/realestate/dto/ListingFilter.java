package com.devcamp.realestate.dto;

import java.math.BigDecimal;

/** Bộ lọc của trang danh mục. Trường nào để trống thì bỏ qua. */
public record ListingFilter(
        String keyword, Integer type, Integer request,
        Integer provinceId, Integer districtId, Integer projectId,
        Long minPrice, Long maxPrice, BigDecimal minAcreage, BigDecimal maxAcreage,
        Integer bedroom, Integer direction, Integer bath, Integer legalDoc, String sort) {
}
