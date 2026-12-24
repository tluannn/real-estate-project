package com.devcamp.realestate.controller;

import com.devcamp.realestate.service.StatsService;
import com.devcamp.realestate.service.UploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Tag(name = "Dashboard và tải ảnh")
public class AdminController {

    private final StatsService stats;
    private final UploadService uploads;

    public AdminController(StatsService stats, UploadService uploads) {
        this.stats = stats;
        this.uploads = uploads;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Số liệu tổng hợp")
    public Map<String, Object> dashboard() {
        return stats.forDashboard();
    }

    @PostMapping(path = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Tải một ảnh lên (JPG, PNG, GIF, tối đa 5 MB)")
    public Map<String, String> upload(@RequestParam MultipartFile file) {
        return Map.of("name", uploads.save(file));
    }
}
