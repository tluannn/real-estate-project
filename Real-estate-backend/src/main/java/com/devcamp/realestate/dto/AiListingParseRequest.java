package com.devcamp.realestate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Yêu cầu bóc tách đoạn tin rao thành dữ liệu biểu mẫu đăng tin. */
public record AiListingParseRequest(
        @NotBlank(message = "Vui lòng dán nội dung tin cần phân tích")
        @Size(max = 3000, message = "Nội dung tối đa 3000 ký tự")
        String rawText) {
}
