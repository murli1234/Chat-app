package com.aichat.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StatusMessage {
    private Long userId;
    private String email;
    private String status;   // "ONLINE" | "OFFLINE"
}
