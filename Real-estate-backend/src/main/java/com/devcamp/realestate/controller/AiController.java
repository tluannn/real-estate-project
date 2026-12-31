package com.devcamp.realestate.controller;

import com.devcamp.realestate.dto.AiChatRequest;
import com.devcamp.realestate.dto.AiChatResponse;
import com.devcamp.realestate.dto.AiListingDraftRequest;
import com.devcamp.realestate.dto.AiListingDraftResponse;
import com.devcamp.realestate.dto.AiListingParseRequest;
import com.devcamp.realestate.dto.AiListingParseResponse;
import com.devcamp.realestate.dto.AiSearchRequest;
import com.devcamp.realestate.dto.AiSearchResponse;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.service.AiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** API trợ lý AI cho tìm kiếm ngôn ngữ tự nhiên và hỗ trợ đăng tin. */
@RestController
@Tag(name = "Trợ lý AI")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/api/public/ai/chat")
    @Operation(summary = "Trò chuyện với trợ lý AI Home24h: tìm tin thật, đánh giá tin đang xem")
    public AiChatResponse chat(@Valid @RequestBody AiChatRequest req, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        return aiService.chat(req.message(), req.listingId(), "ip:" + (ip == null ? "unknown" : ip));
    }

    @PostMapping("/api/public/ai/search")
    @Operation(summary = "Chuyển câu hỏi tiếng Việt tự nhiên thành bộ lọc danh mục")
    public AiSearchResponse search(@Valid @RequestBody AiSearchRequest req, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        return aiService.search(req.query(), "ip:" + (ip == null ? "unknown" : ip));
    }

    @PostMapping("/api/ai/listing/parse")
    @Operation(summary = "Bóc tách đoạn tin rao thành dữ liệu biểu mẫu đăng tin")
    public AiListingParseResponse parseListing(@Valid @RequestBody AiListingParseRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return aiService.parseListing(req.rawText(), "user:" + user.role() + ":" + user.id());
    }

    @PostMapping("/api/ai/listing/draft")
    @Operation(summary = "Gợi ý tiêu đề, mô tả và kiểm tra mâu thuẫn từ thông số trên biểu mẫu")
    public AiListingDraftResponse draftListing(@Valid @RequestBody AiListingDraftRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return aiService.draftListing(req, "user:" + user.role() + ":" + user.id());
    }
}
