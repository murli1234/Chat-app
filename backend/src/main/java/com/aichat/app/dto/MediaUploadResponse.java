package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MediaUploadResponse {
    private String fileName;        // UUID-based stored filename
    private String originalName;    // original filename from client
    private String contentType;     // MIME type
    private long   size;            // bytes
    private String fileUrl;         // public URL to access the file
}
