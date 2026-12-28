package com.devcamp.realestate.dto;

import com.devcamp.realestate.entity.RealEstate;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Các trường khách được phép gửi khi đăng tin. Trạng thái và người đăng do máy chủ đặt. */
public record ListingRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề")
        @Size(max = 200, message = "Chỉ được nhập tối đa {max} ký tự") String title,
        @NotNull(message = "Vui lòng chọn loại")
        @Min(value = 0, message = "Loại bất động sản không hợp lệ")
        @Max(value = 5, message = "Loại bất động sản không hợp lệ") Integer type,
        @NotNull(message = "Vui lòng chọn nhu cầu") Integer request,
        @NotNull(message = "Vui lòng chọn tỉnh/thành") Integer provinceId,
        @NotNull(message = "Vui lòng chọn quận/huyện") Integer districtId,
        Integer wardsId,
        Integer projectId,
        @NotBlank(message = "Vui lòng nhập địa chỉ")
        @Size(max = 500, message = "Chỉ được nhập tối đa {max} ký tự") String address,
        @PositiveOrZero(message = "Giá không được âm") Long price,
        @PositiveOrZero(message = "Giá thuê không được âm") Long priceRent,
        @NotNull(message = "Vui lòng nhập diện tích") @Positive(message = "Diện tích phải lớn hơn 0")
        @DecimalMax(value = "1000000", message = "Diện tích tối đa 1.000.000 m²") BigDecimal acreage,
        @Min(value = 0, message = "Hướng không hợp lệ")
        @Max(value = 7, message = "Hướng không hợp lệ") Integer direction,
        @Min(value = 0, message = "Số phòng ngủ phải từ 0 đến 50")
        @Max(value = 50, message = "Số phòng ngủ phải từ 0 đến 50") Integer bedroom,
        @Min(value = 0, message = "Số phòng vệ sinh phải từ 0 đến 50")
        @Max(value = 50, message = "Số phòng vệ sinh phải từ 0 đến 50") Integer bath,
        @Min(value = 0, message = "Nội thất không hợp lệ")
        @Max(value = 3, message = "Nội thất không hợp lệ") Integer furnitureType,
        @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự") String description,
        @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự")
        @Pattern(regexp = RealEstate.PHOTO_PATTERN, message = "Tên ảnh không hợp lệ") String photo) {
}
