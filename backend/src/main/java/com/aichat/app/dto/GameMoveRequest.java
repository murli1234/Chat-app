package com.aichat.app.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GameMoveRequest {
    @NotBlank(message = "gameId is required")
    private String gameId;

    @Min(value = 0, message = "row must be between 0 and 2")
    @Max(value = 2, message = "row must be between 0 and 2")
    private int row;

    @Min(value = 0, message = "col must be between 0 and 2")
    @Max(value = 2, message = "col must be between 0 and 2")
    private int col;
}
