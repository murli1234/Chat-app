package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Pushed over WebSocket to sender and receiver when a message status changes.
 * Clients subscribe to /user/queue/status to receive these events.
 */
@Data @Builder
public class MessageStatusEvent {

    private Long messageId;

    private Long senderId;
    private String senderEmail;

    private Long receiverId;
    private String receiverEmail;

    // "DELIVERED" | "READ"
    private String eventType;

    private boolean delivered;
    private LocalDateTime deliveredAt;

    private boolean read;
    private LocalDateTime readAt;

    private LocalDateTime eventTime;
}
