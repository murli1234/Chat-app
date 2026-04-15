package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/test")
public class TestController {

    /**
     * JWT-protected smoke-test endpoint.
     * Returns 200 + caller identity when a valid Bearer token is supplied.
     * Returns 401 when token is missing, expired, or tampered.
     */
    @GetMapping("/secure")
    public ResponseEntity<ApiResponse<Map<String, Object>>> secureEndpoint(
            @AuthenticationPrincipal UserDetails userDetails) {

        log.debug("Secure endpoint accessed by: {}", userDetails.getUsername());

        Map<String, Object> payload = Map.of(
                "message", "JWT authentication is working correctly",
                "authenticatedAs", userDetails.getUsername(),
                "roles", userDetails.getAuthorities().stream()
                        .map(a -> a.getAuthority()).toList(),
                "serverTime", LocalDateTime.now().toString()
        );

        return ResponseEntity.ok(ApiResponse.success("Secure endpoint reached", payload));
    }
}
