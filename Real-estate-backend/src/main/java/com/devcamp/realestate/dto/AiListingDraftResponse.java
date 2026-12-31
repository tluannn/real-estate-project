package com.devcamp.realestate.dto;

import java.util.List;

/** Tiêu đề và mô tả gợi ý kèm cảnh báo đối chiếu (nếu có). */
public record AiListingDraftResponse(
        String title,
        String description,
        List<String> warnings,
        String mode) {
}
