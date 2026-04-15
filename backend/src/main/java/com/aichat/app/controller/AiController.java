package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import com.aichat.app.dto.SuggestionRequest;
import com.aichat.app.dto.SuggestionResponse;
import com.aichat.app.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    /**
     * POST /api/ai/suggestions
     * JWT protected. Returns exactly 3 short reply suggestions for the given message.
     * Falls back to static suggestions if the AI provider is unavailable.
     */
    @PostMapping("/suggestions")
    public ResponseEntity<ApiResponse<SuggestionResponse>> getSuggestions(
            @Valid @RequestBody SuggestionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.debug("Suggestion request from={} lang={}", userDetails.getUsername(), request.getLanguage());

        SuggestionResponse response = aiService.getSuggestions(request);
        return ResponseEntity.ok(ApiResponse.success("Suggestions generated", response));
    }
}
