package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import com.aichat.app.dto.MediaUploadResponse;
import com.aichat.app.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {

    private final StorageService storageService;

    /**
     * POST /api/media/upload
     * Accepts a single multipart file. JWT required.
     * Returns file metadata including the public URL to embed in a chat message.
     *
     * Usage flow:
     *   1. Client uploads file → receives fileUrl
     *   2. Client sends chat message with mediaUrl=fileUrl and mediaType=IMAGE|FILE
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MediaUploadResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.debug("Upload request from={} file={} size={}",
                userDetails.getUsername(),
                file.getOriginalFilename(),
                file.getSize());

        MediaUploadResponse response = storageService.store(file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("File uploaded successfully", response));
    }
}
