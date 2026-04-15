package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TranslationResponse {
    private String originalText;
    private String translatedText;
    /** Effective source language — may differ from request when sourceLang="auto". */
    private String sourceLangDetected;
    private String targetLang;
    /** "provider" when live translation used, "fallback" when original text returned. */
    private String source;
    private String provider;
}
