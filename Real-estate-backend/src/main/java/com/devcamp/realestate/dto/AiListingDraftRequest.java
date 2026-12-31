package com.devcamp.realestate.dto;

import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Thông số hiện tại trên form để AI gợi ý tiêu đề và mô tả tin. */
public record AiListingDraftRequest(
        String title,
        Integer request,
        Integer type,
        Integer provinceId,
        Integer districtId,
        Integer projectId,
        String address,
        Long price,
        Long priceRent,
        BigDecimal acreage,
        Integer direction,
        Integer bedroom,
        Integer bath,
        Integer furnitureType,
        @Size(max = 1000, message = "Ghi chú thêm tối đa 1000 ký tự")
        String notes) {
}
