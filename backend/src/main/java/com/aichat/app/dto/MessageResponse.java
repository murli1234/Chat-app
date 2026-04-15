package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data @Builder
public class MessageResponse {
    private Long id;
    private Long senderId;
    private String senderName;
    private String senderEmail;
    private Long receiverId;
    private String receiverName;
    private String receiverEmail;
    private String content;
    private String messageType;
    // Phase 4: media attachment fields (null for text-only messages)
    private String mediaUrl;
    private String mediaType;
    private LocalDateTime timestamp;
    private boolean delivered;
    private LocalDateTime deliveredAt;
    private boolean read;
    private LocalDateTime readAt;
}
