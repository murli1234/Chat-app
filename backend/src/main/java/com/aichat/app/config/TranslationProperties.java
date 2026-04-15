package com.aichat.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.translation")
public class TranslationProperties {

    /** Master switch — false means always return fallback (original text). */
    private boolean enabled = true;

    /** Provider label used in response metadata. */
    private String provider = "libretranslate";

    /** Base URL of the translation API endpoint. */
    private String baseUrl = "https://libretranslate.com";

    /**
     * API key — optional for some LibreTranslate instances.
     * Inject via env var TRANSLATE_API_KEY. Never log this value.
     */
    private String apiKey = "";

    /** HTTP timeout in milliseconds before falling back. */
    private int timeoutMs = 5000;

    /** When true, return original text unchanged on provider failure. */
    private boolean fallbackEnabled = true;

    /** Accepted BCP-47 language codes (plus "auto" for source detection). */
    private List<String> supportedLanguages = List.of("en", "hi", "auto");
}
