package com.aichat.app.service;

import com.aichat.app.dto.MessageResponse;
import com.aichat.app.dto.MessageStatusEvent;
import com.aichat.app.entity.Message;
import com.aichat.app.entity.User;
import com.aichat.app.exception.BadRequestException;
import com.aichat.app.exception.ResourceNotFoundException;
import com.aichat.app.repository.MessageRepository;
import com.aichat.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageStatusService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChatService chatService;

    // ── Mark single message delivered ─────────────────────────────────────────

    @Transactional
    public MessageResponse markDelivered(Long messageId, String receiverEmail) {
        User receiver = findUserByEmail(receiverEmail);
        Message message = findMessageForReceiver(messageId, receiver);

        if (message.isDelivered()) {
            // Idempotent — already delivered, just return current state
            return chatService.toResponse(message);
        }

        message.setDelivered(true);
        message.setDeliveredAt(LocalDateTime.now());
        messageRepository.save(message);

        log.debug("Message id={} marked delivered by receiver={}", messageId, receiverEmail);
        pushStatusEvent(message, "DELIVERED");

        return chatService.toResponse(message);
    }

    // ── Mark single message read ──────────────────────────────────────────────

    @Transactional
    public MessageResponse markRead(Long messageId, String receiverEmail) {
        User receiver = findUserByEmail(receiverEmail);
        Message message = findMessageForReceiver(messageId, receiver);

        if (message.isRead()) {
            return chatService.toResponse(message);
        }

        LocalDateTime now = LocalDateTime.now();

        // Consistency rule: read=true implies delivered=true
        if (!message.isDelivered()) {
            message.setDelivered(true);
            message.setDeliveredAt(now);
        }
        message.setRead(true);
        message.setReadAt(now);
        messageRepository.save(message);

        log.debug("Message id={} marked read by receiver={}", messageId, receiverEmail);
        pushStatusEvent(message, "READ");

        return chatService.toResponse(message);
    }

    // ── Bulk mark all messages from otherUser as read ─────────────────────────

    @Transactional
    public int markAllRead(String receiverEmail, Long senderUserId) {
        User receiver = findUserByEmail(receiverEmail);
        User sender   = findUserById(senderUserId);

        List<Message> unread = messageRepository.findBySenderAndReceiverAndReadFalse(sender, receiver);
        if (unread.isEmpty()) return 0;

        LocalDateTime now = LocalDateTime.now();
        List<Long> ids = unread.stream().map(Message::getId).toList();

        // Single bulk UPDATE — avoids N individual saves
        messageRepository.markAllRead(ids, now);
        messageRepository.flush();

        log.debug("Bulk read: {} messages from sender={} to receiver={}", ids.size(), sender.getEmail(), receiverEmail);

        // Push one READ event per message so sender sees each tick update
        unread.forEach(m -> {
            m.setDelivered(true);
            m.setDeliveredAt(m.getDeliveredAt() != null ? m.getDeliveredAt() : now);
            m.setRead(true);
            m.setReadAt(now);
            pushStatusEvent(m, "READ");
        });

        return ids.size();
    }

    // ── WebSocket status push ─────────────────────────────────────────────────

    private void pushStatusEvent(Message message, String eventType) {
        MessageStatusEvent event = MessageStatusEvent.builder()
                .messageId(message.getId())
                .senderId(message.getSender().getId())
                .senderEmail(message.getSender().getEmail())
                .receiverId(message.getReceiver().getId())
                .receiverEmail(message.getReceiver().getEmail())
                .eventType(eventType)
                .delivered(message.isDelivered())
                .deliveredAt(message.getDeliveredAt())
                .read(message.isRead())
                .readAt(message.getReadAt())
                .eventTime(LocalDateTime.now())
                .build();

        // Notify sender — they see the tick update on their sent message
        messagingTemplate.convertAndSendToUser(
                message.getSender().getEmail(),
                "/queue/status",
                event
        );

        // Notify receiver — for multi-device sync
        messagingTemplate.convertAndSendToUser(
                message.getReceiver().getEmail(),
                "/queue/status",
                event
        );

        log.debug("Status event {} pushed for messageId={} to sender={} and receiver={}",
                eventType, message.getId(),
                message.getSender().getEmail(), message.getReceiver().getEmail());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Loads message and validates the caller is the receiver.
     * Returns 404 if message not found, 403 if caller is not the receiver.
     */
    private Message findMessageForReceiver(Long messageId, User receiver) {
        // First check message exists at all
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found: " + messageId));

        // Then enforce ownership — only receiver can update status
        if (!message.getReceiver().getId().equals(receiver.getId())) {
            throw new AccessDeniedException(
                    "User " + receiver.getEmail() + " is not the receiver of message " + messageId);
        }
        return message;
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
