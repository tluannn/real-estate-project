package com.devcamp.realestate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Yêu cầu trò chuyện với trợ lý AI Home24h. */
public record AiChatRequest(
        @NotBlank(message = "Vui lòng nhập nội dung trò chuyện")
        @Size(max = 500, message = "Tin nhắn tối đa 500 ký tự")
        String message,
        Integer listingId) {
}
