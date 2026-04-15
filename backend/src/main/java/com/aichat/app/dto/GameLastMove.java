package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GameLastMove {
    private Long userId;
    private String userEmail;
    private String symbol;
    private int row;
    private int col;
}
