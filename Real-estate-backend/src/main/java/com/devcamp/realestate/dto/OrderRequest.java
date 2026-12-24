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
        @NotNull(message = "Thiếu tin bất động sản") Integer realestateId,
        @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 255) String fullName,
        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 số, bắt đầu bằng 0") String phone,
        @Email(message = "Email chưa đúng định dạng") @Size(max = 150) String email,
        @NotNull(message = "Vui lòng chọn yêu cầu") @Min(0) @Max(2) Integer orderType,
        @FutureOrPresent(message = "Ngày hẹn phải từ hôm nay trở đi") LocalDate visitDate,
        @Size(max = 1000, message = "Lời nhắn dài tối đa 1000 ký tự") String message) {
}
