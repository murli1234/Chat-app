package com.aichat.app.config;

import com.aichat.app.dto.StatusMessage;
import com.aichat.app.entity.User;
import com.aichat.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handleConnect(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String email = getPrincipalEmail(accessor);
        if (email == null) return;

        userRepository.findByEmail(email).ifPresent(user -> {
            user.setStatus(User.UserStatus.ONLINE);
            userRepository.save(user);
            broadcastStatus(user, "ONLINE");
            log.info("User ONLINE: {} (session: {})", email, accessor.getSessionId());
        });
    }

    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String email = getPrincipalEmail(accessor);
        if (email == null) return;

        userRepository.findByEmail(email).ifPresent(user -> {
            user.setStatus(User.UserStatus.OFFLINE);
            userRepository.save(user);
            broadcastStatus(user, "OFFLINE");
            log.info("User OFFLINE: {} (session: {})", email, accessor.getSessionId());
        });
    }

    private void broadcastStatus(User user, String status) {
        StatusMessage payload = StatusMessage.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .status(status)
                .build();
        // All subscribed clients receive presence updates
        messagingTemplate.convertAndSend("/topic/status", payload);
    }

    private String getPrincipalEmail(StompHeaderAccessor accessor) {
        if (accessor.getUser() instanceof org.springframework.security.core.Authentication auth) {
            Object principal = auth.getPrincipal();
            if (principal instanceof UserDetails ud) return ud.getUsername();
        }
        return null;
    }
}
