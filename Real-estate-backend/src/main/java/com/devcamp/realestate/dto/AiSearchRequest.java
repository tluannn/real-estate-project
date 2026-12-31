package com.devcamp.realestate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Yêu cầu tìm kiếm nhà đất bằng ngôn ngữ tự nhiên. */
public record AiSearchRequest(
        @NotBlank(message = "Vui lòng nhập nhu cầu tìm kiếm")
        @Size(max = 300, message = "Nội dung tìm kiếm tối đa 300 ký tự")
        String query) {
}
