package com.devcamp.realestate.dto;

import java.util.List;
import java.util.Map;

/** Phản hồi của khung chat trợ lý AI Home24h kèm tin thật từ database. */
public record AiChatResponse(
        String reply,
        Map<String, Object> filters,
        List<ListingCard> listings,
        long totalElements,
        List<String> chips,
        String mode) {
}
