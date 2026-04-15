package com.aichat.app.service;

import com.aichat.app.config.AiProperties;
import com.aichat.app.dto.SuggestionRequest;
import com.aichat.app.dto.SuggestionResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
public class AiService {

    private static final int REQUIRED_COUNT = 3;

    private static final List<String> FALLBACK_SUGGESTIONS = List.of(
            "Sure, sounds good!",
            "Thanks for letting me know.",
            "Got it, I'll check that out."
    );

    private static final String SYSTEM_PROMPT =
            "You are a smart chat assistant generating quick replies. " +
            "Analyze the conversation and suggest exactly 3 short friendly replies under 10 words each to respond to the Latest message. " +
            "CRITICAL: Return ONLY a raw JSON array of 3 strings. absolutely no other text, no markdown, no intro. " +
            "Example: [\"Sounds great!\", \"Thanks!\", \"I'll check it out.\"]";

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;

    private final ChatClient chatClient;

    @Autowired
    public AiService(AiProperties aiProperties, ObjectMapper objectMapper, ObjectProvider<ChatClient.Builder> builderProvider) {
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
        
        ChatClient.Builder builder = builderProvider.getIfAvailable();
        if (builder != null) {
            log.info("ChatClient.Builder available. Initializing AI ChatClient.");
            this.chatClient = builder.build();
        } else {
            log.warn("ChatClient.Builder NOT available! AI features will run in fallback offline mode.");
            this.chatClient = null;
        }
    }

    public SuggestionResponse getSuggestions(SuggestionRequest request) {
        // Fall back immediately if AI is disabled or no client bean is available
        if (!aiProperties.isEnabled() || chatClient == null) {
            log.debug("AI unavailable (enabled={}, clientPresent={}) — returning fallback",
                    aiProperties.isEnabled(), chatClient != null);
            return buildFallback();
        }

        try {
            String userPrompt = buildUserPrompt(request);
            log.debug("Calling AI provider={} model={} timeoutMs={}",
                    aiProperties.getProvider(), aiProperties.getModel(), aiProperties.getTimeoutMs());

            // Run the blocking ChatClient call on a virtual/common-pool thread so we can
            // enforce app.ai.timeout-ms without blocking the request thread indefinitely.
            String raw = CompletableFuture
                    .supplyAsync(() -> chatClient.prompt()
                            .system(SYSTEM_PROMPT)
                            .user(userPrompt)
                            .call()
                            .content())
                    .get(aiProperties.getTimeoutMs(), TimeUnit.MILLISECONDS);

            List<String> suggestions = parseAndSanitize(raw);
            log.debug("AI returned {} suggestions", suggestions.size());

            return SuggestionResponse.builder()
                    .suggestions(suggestions)
                    .source("ai")
                    .model(aiProperties.getModel())
                    .provider(aiProperties.getProvider())
                    .build();

        } catch (TimeoutException e) {
            log.warn("AI call timed out after {}ms — returning fallback", aiProperties.getTimeoutMs());
            return buildFallback();

        } catch (Exception e) {
            // Never log the raw API key — sanitize first
            log.warn("AI provider call failed [{}]: {} — returning fallback",
                    e.getClass().getSimpleName(), sanitizeMessage(e.getMessage()));
            return buildFallback();
        }
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private String buildUserPrompt(SuggestionRequest request) {
        StringBuilder sb = new StringBuilder();

        if (StringUtils.hasText(request.getContext())) {
            sb.append("Recent conversation:\n")
              .append(request.getContext().strip())
              .append("\n\n");
        }

        sb.append("Latest message: ").append(request.getMessage().strip());

        if (!"en".equalsIgnoreCase(request.getLanguage())) {
            sb.append("\n\nReply in language: ").append(request.getLanguage());
        }

        return sb.toString();
    }

    /**
     * Parses the model output as a JSON array.
     * Strips markdown code fences if the model wraps output in ```json ... ```.
     * Deduplicates, trims whitespace, and pads with fallback items if fewer than 3 returned.
     */
    private List<String> parseAndSanitize(String raw) {
        String cleaned = raw == null ? "" : raw.strip();

        // Handle markdown code blocks gracefully
        if (cleaned.contains("```json")) {
            int start = cleaned.indexOf("```json") + 7;
            int end = cleaned.indexOf("```", start);
            if (end != -1) {
                cleaned = cleaned.substring(start, end).strip();
            }
        } else {
            // Extract the FIRST array block to prevent grabbing trailing text or secondary brackets
            int startIndex = cleaned.indexOf('[');
            int endIndex = cleaned.indexOf(']', startIndex);
            if (startIndex != -1 && endIndex != -1 && startIndex < endIndex) {
                cleaned = cleaned.substring(startIndex, endIndex + 1);
            } else {
                log.warn("No JSON array brackets found in raw response");
                cleaned = "[]";
            }
        }

        List<String> parsed = new ArrayList<>();
        try {
            parsed = objectMapper.readValue(cleaned, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse AI response as JSON array — will pad with fallback items. Raw preview: {}",
                     raw.length() > 100 ? raw.substring(0, 100) : raw);
            // On parse fail, we just leave 'parsed' empty and let the loop below 
            // fill it with friendly fallback suggestions.
        }

        Set<String> seen = new LinkedHashSet<>();
        for (String s : parsed) {
            if (StringUtils.hasText(s)) seen.add(s.strip());
        }

        List<String> result = new ArrayList<>(seen);
        for (int i = result.size(); i < REQUIRED_COUNT; i++) {
            result.add(FALLBACK_SUGGESTIONS.get(i));
        }

        return result.subList(0, REQUIRED_COUNT);
    }

    /** Scrubs the real API key from exception messages before logging. */
    private String sanitizeMessage(String message) {
        if (message == null) return "null";
        String key = aiProperties.getApiKey();
        if (StringUtils.hasText(key) && !"demo-key".equals(key)) {
            return message.replace(key, "[REDACTED]");
        }
        return message;
    }

    private SuggestionResponse buildFallback() {
        return SuggestionResponse.builder()
                .suggestions(FALLBACK_SUGGESTIONS)
                .source("fallback")
                .model(null)
                .provider(aiProperties.getProvider())
                .build();
    }
}
