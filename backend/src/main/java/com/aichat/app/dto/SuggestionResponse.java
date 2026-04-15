package com.aichat.app.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SuggestionResponse {

    /** Always exactly 3 suggestion strings. */
    private List<String> suggestions;

    /** "ai" when provider responded, "fallback" when static defaults were used. */
    private String source;

    /** Model name that generated the suggestions (null when source=fallback). */
    private String model;

    /** Provider label from config. */
    private String provider;
}
