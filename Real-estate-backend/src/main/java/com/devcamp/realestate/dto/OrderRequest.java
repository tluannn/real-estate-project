package com.devcamp.realestate.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record OrderRequest(
        @NotNull(groups = Create.class, message = "Thiếu tin bất động sản") Integer realestateId,
        @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 255, message = "Họ tên tối đa 255 ký tự") String fullName,
        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 số, bắt đầu bằng 0") String phone,
        @Email(message = "Địa chỉ thư điện tử chưa đúng định dạng") @Size(max = 150, message = "Thư điện tử tối đa 150 ký tự") String email,
        @NotNull(message = "Vui lòng chọn yêu cầu") @Min(value = 0, message = "Yêu cầu không hợp lệ") @Max(value = 2, message = "Yêu cầu không hợp lệ") Integer orderType,
        @FutureOrPresent(message = "Ngày hẹn phải từ hôm nay trở đi") LocalDate visitDate,
        @Size(max = 1000, message = "Lời nhắn dài tối đa 1000 ký tự") String message) {
    public interface Create extends jakarta.validation.groups.Default {}
}
