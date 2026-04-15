package com.aichat.app.service;

import com.aichat.app.dto.AuthResponse;
import com.aichat.app.dto.LoginRequest;
import com.aichat.app.dto.RegisterRequest;
import com.aichat.app.entity.User;
import com.aichat.app.exception.BadRequestException;
import com.aichat.app.repository.UserRepository;
import com.aichat.app.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] CHAT_ID_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .chatId(generateUniqueChatId())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        userRepository.save(user);
        log.info("New user registered: {}", user.getEmail());

        String token = jwtUtil.generateToken(user.getEmail());
        return buildAuthResponse(user, token);
    }

    public AuthResponse login(LoginRequest request) {
        // Throws BadCredentialsException if invalid — caught by GlobalExceptionHandler
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (user.getChatId() == null || user.getChatId().isBlank()) {
            user.setChatId(generateUniqueChatId());
        }

        // Update status to ONLINE
        user.setStatus(User.UserStatus.ONLINE);
        userRepository.save(user);

        log.info("User logged in: {}", user.getEmail());
        String token = jwtUtil.generateToken(user.getEmail());
        return buildAuthResponse(user, token);
    }

    private AuthResponse buildAuthResponse(User user, String token) {
        return AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .chatId(user.getChatId())
                .build();
    }

    private String generateUniqueChatId() {
        String candidate;
        do {
            StringBuilder sb = new StringBuilder("CHAT-");
            for (int i = 0; i < 6; i++) {
                sb.append(CHAT_ID_CHARS[RANDOM.nextInt(CHAT_ID_CHARS.length)]);
            }
            candidate = sb.toString();
        } while (userRepository.existsByChatId(candidate));
        return candidate;
    }
}
