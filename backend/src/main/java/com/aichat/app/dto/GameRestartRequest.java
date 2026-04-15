package com.aichat.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GameRestartRequest {
    @NotBlank(message = "gameId is required")
    private String gameId;
}
