package com.devcamp.realestate.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Dữ liệu một tin cho trang khách hàng. Không chứa thông tin riêng của người đăng. */
public record ListingCard(
        Integer id, String title, Integer type, Integer request,
        String address, String province, String district, String ward, String street,
        Integer projectId, String project,
        Long price, Integer priceRent, BigDecimal acreage, BigDecimal wallArea,
        Integer bedroom, Integer bath, Integer balcony, Integer direction, Integer furnitureType,
        Integer totalFloors, Integer numberFloors, Integer legalDoc,
        String description, String photo, Integer viewNum, Integer status,
        Double lat, Double lng, LocalDateTime dateCreate,
        Integer provinceId, Integer districtId, Integer wardsId) {
}
