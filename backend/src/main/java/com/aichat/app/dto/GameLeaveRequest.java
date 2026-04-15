package com.aichat.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GameLeaveRequest {
    @NotBlank(message = "gameId is required")
    private String gameId;
}
