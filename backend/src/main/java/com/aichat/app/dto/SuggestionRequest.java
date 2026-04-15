package com.aichat.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SuggestionRequest {

    @NotBlank(message = "message must not be blank")
    @Size(max = 500, message = "message must not exceed 500 characters")
    private String message;

    /** Optional: recent chat lines for context (e.g. last 3 messages joined by newline). */
    @Size(max = 1000, message = "context must not exceed 1000 characters")
    private String context;

    /** Optional: BCP-47 language tag, e.g. "en", "hi". Defaults to "en". */
    private String language = "en";
}
