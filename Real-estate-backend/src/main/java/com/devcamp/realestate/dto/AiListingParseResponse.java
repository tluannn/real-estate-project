package com.devcamp.realestate.dto;

import java.math.BigDecimal;
import java.util.List;

/** Kết quả bóc tách đoạn tin rao cho trang đăng tin. */
public record AiListingParseResponse(
        String title,
        Integer request,
        Integer type,
        Integer provinceId,
        Integer districtId,
        Integer wardsId,
        Integer projectId,
        String address,
        Long price,
        Long priceRent,
        BigDecimal acreage,
        Integer direction,
        Integer bedroom,
        Integer bath,
        Integer furnitureType,
        String description,
        List<String> warnings,
        String mode) {
}
