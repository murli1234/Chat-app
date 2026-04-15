package com.aichat.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MessagePreviewRequest {

    @NotBlank(message = "text must not be blank")
    @Size(max = 1000, message = "text must not exceed 1000 characters")
    private String text;

    @NotBlank(message = "targetLang is required")
    private String targetLang;
}
