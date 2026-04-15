package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data @Builder
public class ConversationResponse {
    private Long userId;
    private String userName;
    private String userEmail;
    private String userStatus;
    private String lastMessage;
    private LocalDateTime lastMessageTime;
    private long unreadCount;
}
