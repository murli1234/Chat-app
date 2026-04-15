package com.aichat.app.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MessageRequest {

    @NotNull(message = "receiverId is required")
    private Long receiverId;

    // Optional — at least one of content or mediaUrl must be present (validated in service)
    private String content;

    // Optional — required only when mediaUrl is provided
    private String mediaUrl;

    // "IMAGE" or "FILE" — required when mediaUrl is present
    private String mediaType;
}
