package com.aichat.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    /** Master switch — set false to always return fallback suggestions. */
    private boolean enabled = true;

    /** Provider label (informational, used in response metadata). */
    private String provider = "openai-compatible";

    /** Base URL of the OpenAI-compatible API endpoint. */
    private String baseUrl = "https://api.openai.com";

    /**
     * API key. Prefer injecting via env var AI_API_KEY.
     * Never log this value.
     */
    private String apiKey = "demo-key";

    /** Model name sent to the provider. */
    private String model = "gpt-3.5-turbo";

    /** HTTP timeout in milliseconds before falling back. */
    private int timeoutMs = 5000;
}
