package com.aichat.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TranslationRequest {

    @NotBlank(message = "text must not be blank")
    @Size(max = 1000, message = "text must not exceed 1000 characters")
    private String text;

    /**
     * BCP-47 source language code, e.g. "en", "hi", or "auto" for detection.
     * Normalized to lowercase in service.
     */
    @NotBlank(message = "sourceLang is required")
    private String sourceLang;

    /**
     * BCP-47 target language code, e.g. "en" or "hi".
     * Normalized to lowercase in service.
     */
    @NotBlank(message = "targetLang is required")
    private String targetLang;
}
