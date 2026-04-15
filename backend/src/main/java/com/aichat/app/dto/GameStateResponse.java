package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class GameStateResponse {
    private String gameId;
    private Long playerXUserId;
    private String playerXEmail;
    private Long playerOUserId;
    private String playerOEmail;
    private String currentTurn;
    private String status;
    private String winner;
    private GameLastMove lastMove;
    private List<List<String>> board;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
