package com.aichat.app.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final StorageProperties storageProperties;

    /**
     * Maps GET /uploads/{filename} to the configured upload directory.
     * Files outside that directory are never reachable because StorageService
     * resolves and validates paths before writing, and the handler only
     * exposes the single flat directory.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadPath = Paths.get(storageProperties.getUploadDir())
                .toAbsolutePath().normalize().toUri().toString();

        // Ensure trailing slash for Spring resource location
        if (!uploadPath.endsWith("/")) uploadPath += "/";

        log.info("Serving static uploads from {} at /uploads/**", uploadPath);

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadPath);
    }
}
