package com.aichat.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    /** Directory where uploaded files are saved. */
    private String uploadDir = "./uploads";

    /** Maximum allowed file size in megabytes. */
    private int maxFileSizeMb = 10;

    /** Allowed MIME content types. */
    private List<String> allowedTypes = List.of(
            "image/jpeg", "image/png", "image/gif", "image/webp",
            "application/pdf", "text/plain", "application/zip"
    );

    /** Base URL prefix used to build public file URLs returned to clients. */
    private String baseUrl = "http://localhost:8080/uploads";
}
