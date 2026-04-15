package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import com.aichat.app.dto.MessagePreviewRequest;
import com.aichat.app.dto.TranslationRequest;
import com.aichat.app.dto.TranslationResponse;
import com.aichat.app.service.TranslationService;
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

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/translation")
@RequiredArgsConstructor
public class TranslationController {

    private final TranslationService translationService;

    /**
     * POST /api/translation/translate
     * JWT protected. Translates text between supported languages.
     * Falls back to original text when provider is unavailable.
     */
    @PostMapping("/translate")
    public ResponseEntity<ApiResponse<TranslationResponse>> translate(
            @Valid @RequestBody TranslationRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.debug("Translate request from={} src={} target={}",
                userDetails.getUsername(), request.getSourceLang(), request.getTargetLang());

        TranslationResponse response = translationService.translate(request);
        return ResponseEntity.ok(ApiResponse.success("Translation complete", response));
    }

    /**
     * POST /api/translation/message-preview
     * JWT protected. Convenience endpoint — translates a chat message
     * using "auto" source detection and returns only the translated text.
     */
    @PostMapping("/message-preview")
    public ResponseEntity<ApiResponse<Map<String, String>>> messagePreview(
            @Valid @RequestBody MessagePreviewRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.debug("Message preview from={} target={}", userDetails.getUsername(), request.getTargetLang());

        TranslationRequest translationRequest = new TranslationRequest();
        translationRequest.setText(request.getText());
        translationRequest.setSourceLang("auto");
        translationRequest.setTargetLang(request.getTargetLang());

        TranslationResponse response = translationService.translate(translationRequest);
        return ResponseEntity.ok(ApiResponse.success("Preview ready",
                Map.of("translatedText", response.getTranslatedText(),
                       "source", response.getSource())));
    }
}
