package com.devcamp.realestate.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Các trường khách được phép gửi khi đăng tin. Trạng thái và người đăng do máy chủ đặt. */
public record ListingRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề") @Size(max = 200) String title,
        @NotNull(message = "Vui lòng chọn loại") @Min(0) @Max(5) Integer type,
        @NotNull(message = "Vui lòng chọn nhu cầu") Integer request,
        @NotNull(message = "Vui lòng chọn tỉnh/thành") Integer provinceId,
        @NotNull(message = "Vui lòng chọn quận/huyện") Integer districtId,
        Integer wardsId,
        Integer projectId,
        @NotBlank(message = "Vui lòng nhập địa chỉ") @Size(max = 500) String address,
        @PositiveOrZero(message = "Giá không được âm") Long price,
        @PositiveOrZero(message = "Giá thuê không được âm") Integer priceRent,
        @NotNull(message = "Vui lòng nhập diện tích") @Positive(message = "Diện tích phải lớn hơn 0") BigDecimal acreage,
        @Min(0) @Max(12) Integer direction,
        @Min(0) @Max(50) Integer bedroom,
        @Min(0) @Max(50) Integer bath,
        Integer furnitureType,
        @Size(max = 2000) String description,
        @Size(max = 2000) String photo) {
}
