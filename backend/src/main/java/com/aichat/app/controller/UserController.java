package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import com.aichat.app.entity.User;
import com.aichat.app.exception.BadRequestException;
import com.aichat.app.exception.ResourceNotFoundException;
import com.aichat.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private static final Pattern CHAT_ID_PATTERN = Pattern.compile("^CHAT-[A-Z0-9]{6}$");

    /**
     * Protected test endpoint — returns current authenticated user profile.
     * Requires valid JWT. Returns 401 if token is missing or invalid.
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMe(
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        log.debug("Profile fetched for: {}", user.getEmail());

        Map<String, Object> profile = Map.of(
                "id", user.getId(),
                "name", user.getName(),
                "email", user.getEmail(),
                "chatId", user.getChatId(),
                "status", user.getStatus()
        );
        return ResponseEntity.ok(ApiResponse.success("Authenticated", profile));
    }

    /**
     * Returns all registered users (excluding current user) — useful for chat list.
     */
    @GetMapping("/all")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAllUsers(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<Map<String, Object>> users = userRepository.findAll().stream()
                .filter(u -> !u.getEmail().equals(userDetails.getUsername()))
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "name", u.getName(),
                        "email", u.getEmail(),
                        "chatId", u.getChatId(),
                        "status", u.getStatus()
                ))
                .toList();

        return ResponseEntity.ok(ApiResponse.success("Users fetched", users));
    }

    @PatchMapping("/chat-id")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateChatId(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> payload) {

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String rawChatId = payload.getOrDefault("chatId", "");
        String chatId = rawChatId.trim().toUpperCase();

        if (!CHAT_ID_PATTERN.matcher(chatId).matches()) {
            throw new BadRequestException("Invalid Chat ID format. Use CHAT-XXXXXX");
        }

        userRepository.findByChatId(chatId).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new BadRequestException("Chat ID already exists");
            }
        });

        user.setChatId(chatId);
        userRepository.save(user);

        Map<String, Object> profile = Map.of(
                "id", user.getId(),
                "name", user.getName(),
                "email", user.getEmail(),
                "chatId", user.getChatId(),
                "status", user.getStatus()
        );
        return ResponseEntity.ok(ApiResponse.success("Chat ID updated", profile));
    }
}
