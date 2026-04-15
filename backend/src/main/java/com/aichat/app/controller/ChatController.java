package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import com.aichat.app.dto.ConversationResponse;
import com.aichat.app.dto.MessageRequest;
import com.aichat.app.dto.MessageResponse;
import com.aichat.app.service.ChatService;
import com.aichat.app.service.MessageStatusService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final MessageStatusService messageStatusService;
    private final SimpMessagingTemplate messagingTemplate;

    // ── WebSocket ─────────────────────────────────────────────────────────────

    /**
     * Client sends STOMP message to /app/chat.send
     *
     * Spring's user-destination resolver maps:
     *   convertAndSendToUser(username, "/queue/messages", payload)
     *   → /user/{username}/queue/messages
     *
     * The username here is the Principal name set by WebSocketAuthInterceptor,
     * which is the user's EMAIL (from JWT subject). Clients must subscribe to
     *   /user/queue/messages
     * and Spring automatically scopes it to their own session principal.
     */
    @MessageMapping("/chat.send")
    public void sendMessage(@Payload MessageRequest request, Principal principal) {
        String senderEmail = principal.getName();
        log.debug("WS message from={} to receiverId={}", senderEmail, request.getReceiverId());

        MessageResponse response = chatService.sendMessage(senderEmail, request);

        // Deliver to receiver — keyed by receiver's email (their Principal name)
        messagingTemplate.convertAndSendToUser(
                response.getReceiverEmail(),
                "/queue/messages",
                response
        );

        // Echo to sender — keyed by sender's email (their Principal name)
        // Ensures multi-tab / multi-device sync
        messagingTemplate.convertAndSendToUser(
                response.getSenderEmail(),
                "/queue/messages",
                response
        );

        log.debug("Message id={} delivered to receiver={} and echoed to sender={}",
                response.getId(), response.getReceiverEmail(), response.getSenderEmail());
    }

    // ── REST ──────────────────────────────────────────────────────────────────

    /**
     * GET /api/chat/history/{otherUserId}
     * Returns full conversation between the logged-in user and otherUserId,
     * sorted oldest → newest.
     */
    @GetMapping("/api/chat/history/{otherUserId}")
    public ResponseEntity<ApiResponse<List<MessageResponse>>> getHistory(
            @PathVariable Long otherUserId,
            @AuthenticationPrincipal UserDetails userDetails) {

        List<MessageResponse> history = chatService.getHistory(userDetails.getUsername(), otherUserId);
        return ResponseEntity.ok(ApiResponse.success("History fetched", history));
    }

    /**
     * GET /api/chat/conversations
     * Returns all users the current user has (or could have) a conversation with,
     * including last message preview and unread count.
     */
    @GetMapping("/api/chat/conversations")
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> getConversations(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<ConversationResponse> conversations = chatService.getConversations(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Conversations fetched", conversations));
    }

    // ── Phase 3: Status endpoints ─────────────────────────────────────────────

    /**
     * PATCH /api/chat/messages/{messageId}/delivered
     * Only the receiver of the message can call this.
     * Returns 403 if caller is not the receiver.
     */
    @PatchMapping("/api/chat/messages/{messageId}/delivered")
    public ResponseEntity<ApiResponse<MessageResponse>> markDelivered(
            @PathVariable Long messageId,
            @AuthenticationPrincipal UserDetails userDetails) {

        MessageResponse response = messageStatusService.markDelivered(messageId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Message marked as delivered", response));
    }

    /**
     * PATCH /api/chat/messages/{messageId}/read
     * Only the receiver of the message can call this.
     * Automatically sets delivered=true if not already set.
     * Returns 403 if caller is not the receiver.
     */
    @PatchMapping("/api/chat/messages/{messageId}/read")
    public ResponseEntity<ApiResponse<MessageResponse>> markRead(
            @PathVariable Long messageId,
            @AuthenticationPrincipal UserDetails userDetails) {

        MessageResponse response = messageStatusService.markRead(messageId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Message marked as read", response));
    }

    /**
     * PATCH /api/chat/history/{otherUserId}/read-all
     * Marks all unread messages FROM otherUserId TO the current user as read.
     * Returns count of messages updated.
     */
    @PatchMapping("/api/chat/history/{otherUserId}/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead(
            @PathVariable Long otherUserId,
            @AuthenticationPrincipal UserDetails userDetails) {

        int count = messageStatusService.markAllRead(userDetails.getUsername(), otherUserId);
        return ResponseEntity.ok(ApiResponse.success("Messages marked as read", Map.of("updated", count)));
    }
}
