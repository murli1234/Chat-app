package com.aichat.app.service;

import com.aichat.app.config.TranslationProperties;
import com.aichat.app.dto.TranslationRequest;
import com.aichat.app.dto.TranslationResponse;
import com.aichat.app.exception.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
public class TranslationService {
    private final TranslationProperties props;
    private final ObjectMapper objectMapper;
    private final ChatClient chatClient;

    @Autowired
    public TranslationService(TranslationProperties props, ObjectMapper objectMapper, ObjectProvider<ChatClient.Builder> builderProvider) {
        this.props = props;
        this.objectMapper = objectMapper;

        ChatClient.Builder builder = builderProvider.getIfAvailable();
        if (builder != null) {
            log.info("TranslationService: ChatClient.Builder available. Initializing Gemini provider.");
            this.chatClient = builder.build();
        } else {
            log.warn("TranslationService: ChatClient.Builder NOT available! Gemini translation disabled.");
            this.chatClient = null;
        }
    }

    public TranslationResponse translate(TranslationRequest request) {
        String src    = request.getSourceLang().toLowerCase().strip();
        String target = request.getTargetLang().toLowerCase().strip();
        String text   = request.getText();

        // Validate language codes against whitelist
        validateLang(src,    "sourceLang");
        validateLang(target, "targetLang");

        // targetLang must not be "auto"
        if ("auto".equals(target)) {
            throw new BadRequestException("targetLang cannot be 'auto'");
        }

        // Same-language shortcut — no provider call needed
        if (!src.equals("auto") && src.equals(target)) {
            log.debug("sourceLang == targetLang ({}), returning text unchanged", src);
            return buildResponse(text, text, src, target, "fallback");
        }

        if (!props.isEnabled()) {
            log.debug("Translation disabled — returning original text");
            return buildResponse(text, text, src, target, "fallback");
        }

        try {
            if ("gemini".equalsIgnoreCase(props.getProvider())) {
                return callGeminiProvider(text, src, target);
            }
            return callProvider(text, src, target);
        } catch (TimeoutException e) {
            log.warn("Translation timed out after {}ms", props.getTimeoutMs());
            return handleProviderFailure(text, src, target);
        } catch (Exception e) {
            log.warn("Translation provider failed [{}]: {} — fallback={}",
                    e.getClass().getSimpleName(), sanitize(e.getMessage()), props.isFallbackEnabled());
            return handleProviderFailure(text, src, target);
        }
    }

    // ── provider call ─────────────────────────────────────────────────────────

    /**
     * Calls the LibreTranslate-compatible REST API.
     * POST {base-url}/translate
     * Body: { q, source, target, api_key }
     * Response: { translatedText, detectedLanguage: { language } }
     */
    private TranslationResponse callProvider(String text, String src, String target)
            throws Exception {

        String body = objectMapper.writeValueAsString(new LibreTranslateRequest(
                text, src, target, props.getApiKey()));

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(props.getBaseUrl().stripTrailing() + "/translate"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(props.getTimeoutMs()))
                .build();

        log.debug("Calling translation provider={} src={} target={}", props.getProvider(), src, target);

        // Enforce timeout via CompletableFuture — same pattern as AiService
        HttpResponse<String> httpResponse = CompletableFuture
                .supplyAsync(() -> {
                    try {
                        return client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
                    } catch (Exception ex) {
                        throw new RuntimeException(ex);
                    }
                })
                .get(props.getTimeoutMs(), TimeUnit.MILLISECONDS);

        if (httpResponse.statusCode() != 200) {
            throw new RuntimeException("Provider returned HTTP " + httpResponse.statusCode());
        }

        JsonNode json = objectMapper.readTree(httpResponse.body());
        String translated = json.path("translatedText").asText(text);

        // LibreTranslate returns detected language when source="auto"
        String detectedLang = src;
        if ("auto".equals(src)) {
            detectedLang = json.path("detectedLanguage").path("language").asText(src);
        }

        log.debug("Translation success: src={} target={} detectedLang={}", src, target, detectedLang);
        return buildResponse(text, translated, detectedLang, target, "provider");
    }

    /**
     * Uses Gemini AI for high-quality translation.
     */
    private TranslationResponse callGeminiProvider(String text, String src, String target)
            throws Exception {

        if (chatClient == null) {
            throw new RuntimeException("Gemini provider requested but ChatClient is not configured");
        }

        String systemPrompt = String.format(
            "You are a professional multilingual translator. " +
            "Your task is to translate the provided text from %s to %s. " +
            "Instructions:\n" +
            "1. If source lang is 'auto', first identify the language of the input.\n" +
            "2. Translate the text into the target language while maintaining the original tone and context.\n" +
            "3. Return ONLY the translated text. Do not provide any meta-talk, notes, or explanations.",
            src, target
        );

        log.debug("Calling Gemini translation provider. src={} target={}", src, target);

        String translated = CompletableFuture
                .supplyAsync(() -> chatClient.prompt()
                        .system(systemPrompt)
                        .user(text)
                        .call()
                        .content())
                .get(props.getTimeoutMs(), TimeUnit.MILLISECONDS);

        if (!StringUtils.hasText(translated)) {
            throw new RuntimeException("Gemini returned empty translation response");
        }

        return buildResponse(text, translated.strip(), src, target, "provider");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private TranslationResponse handleProviderFailure(String text, String src, String target) {
        if (props.isFallbackEnabled()) {
            return buildResponse(text, text, src, target, "fallback");
        }
        throw new RuntimeException("Translation provider unavailable and fallback is disabled");
    }

    private TranslationResponse buildResponse(String original, String translated,
                                               String src, String target, String source) {
        return TranslationResponse.builder()
                .originalText(original)
                .translatedText(translated)
                .sourceLangDetected(src)
                .targetLang(target)
                .source(source)
                .provider(props.getProvider())
                .build();
    }

    private void validateLang(String lang, String fieldName) {
        if (!props.getSupportedLanguages().contains(lang)) {
            throw new BadRequestException(
                    "Unsupported " + fieldName + " '" + lang + "'. Supported: "
                    + props.getSupportedLanguages());
        }
    }

    private String sanitize(String message) {
        if (message == null) return "null";
        String key = props.getApiKey();
        if (StringUtils.hasText(key)) {
            return message.replace(key, "[REDACTED]");
        }
        return message;
    }

    // ── inner record for LibreTranslate request body ──────────────────────────

    private record LibreTranslateRequest(
            String q,
            String source,
            String target,
            String api_key) {}
}
