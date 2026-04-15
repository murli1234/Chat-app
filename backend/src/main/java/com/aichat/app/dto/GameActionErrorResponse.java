package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class GameActionErrorResponse {
    private String code;
    private String action;
    private String gameId;
    private String message;
    private LocalDateTime timestamp;
}
