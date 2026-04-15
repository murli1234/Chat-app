package com.aichat.app.service;

import com.aichat.app.config.StorageProperties;
import com.aichat.app.dto.MediaUploadResponse;
import com.aichat.app.exception.BadRequestException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final StorageProperties storageProperties;
    private Path uploadRoot;

    @PostConstruct
    public void init() {
        uploadRoot = Paths.get(storageProperties.getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadRoot);
            log.info("Upload directory ready: {}", uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory: " + uploadRoot, e);
        }
    }

    /**
     * Validates and stores the uploaded file.
     * Returns metadata including the public URL.
     */
    public MediaUploadResponse store(MultipartFile file) {
        validateFile(file);

        String originalName = StringUtils.cleanPath(file.getOriginalFilename());
        String extension    = extractExtension(originalName);
        String storedName   = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);

        Path targetPath = uploadRoot.resolve(storedName).normalize();

        // Path traversal guard — resolved path must stay inside uploadRoot
        if (!targetPath.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid file path detected");
        }

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Failed to store file {}: {}", storedName, e.getMessage());
            throw new BadRequestException("Failed to store file: " + e.getMessage());
        }

        String fileUrl = storageProperties.getBaseUrl().stripTrailing() + "/" + storedName;

        log.info("File stored: {} ({} bytes) as {}", originalName, file.getSize(), storedName);

        return MediaUploadResponse.builder()
                .fileName(storedName)
                .originalName(originalName)
                .contentType(file.getContentType())
                .size(file.getSize())
                .fileUrl(fileUrl)
                .build();
    }

    /**
     * Resolves a stored filename to its absolute Path.
     * Used by the static resource handler to serve files.
     */
    public Path resolve(String filename) {
        Path resolved = uploadRoot.resolve(StringUtils.cleanPath(filename)).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new BadRequestException("Access denied: invalid file path");
        }
        return resolved;
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File must not be empty");
        }

        long maxBytes = (long) storageProperties.getMaxFileSizeMb() * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new BadRequestException(
                    "File size " + (file.getSize() / 1024 / 1024) + " MB exceeds limit of "
                    + storageProperties.getMaxFileSizeMb() + " MB");
        }

        String contentType = file.getContentType();
        if (contentType == null || !storageProperties.getAllowedTypes().contains(contentType)) {
            throw new BadRequestException(
                    "File type '" + contentType + "' is not allowed. Allowed: "
                    + storageProperties.getAllowedTypes());
        }

        String name = StringUtils.cleanPath(file.getOriginalFilename());
        if (name.contains("..") || name.contains("/") || name.contains("\\")) {
            throw new BadRequestException("Filename contains invalid characters: " + name);
        }
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
