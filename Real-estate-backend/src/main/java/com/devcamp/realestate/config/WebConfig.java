package com.devcamp.realestate.config;

import com.devcamp.realestate.service.UploadService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Cho phép mở ảnh đã tải lên tại /uploads/ten-file. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final UploadService uploads;

    public WebConfig(UploadService uploads) {
        this.uploads = uploads;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**").addResourceLocations(uploads.getFolder().toUri().toString());
    }
}
