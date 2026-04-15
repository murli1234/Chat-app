package com.aichat.app.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GameCreateRequest {
    @NotNull(message = "opponentUserId is required")
    private Long opponentUserId;
}
