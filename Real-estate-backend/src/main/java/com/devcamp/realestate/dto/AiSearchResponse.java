package com.devcamp.realestate.dto;

import java.util.List;
import java.util.Map;

/** Kết quả chuyển câu hỏi tự nhiên thành bộ lọc danh mục. */
public record AiSearchResponse(
        Map<String, Object> filters,
        String summary,
        List<String> chips,
        String mode) {
}
