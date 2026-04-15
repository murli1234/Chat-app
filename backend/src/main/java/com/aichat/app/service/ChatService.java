package com.aichat.app.service;

import com.aichat.app.dto.ConversationResponse;
import com.aichat.app.dto.MessageRequest;
import com.aichat.app.dto.MessageResponse;
import com.aichat.app.entity.Message;
import com.aichat.app.entity.User;
import com.aichat.app.exception.BadRequestException;
import com.aichat.app.exception.ResourceNotFoundException;
import com.aichat.app.repository.MessageRepository;
import com.aichat.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    @Transactional
    public MessageResponse sendMessage(String senderEmail, MessageRequest request) {
        User sender   = findUserByEmail(senderEmail);
        User receiver = findUserById(request.getReceiverId());

        if (sender.getId().equals(receiver.getId())) {
            throw new BadRequestException("Cannot send a message to yourself");
        }

        // Validation: at least one of content or mediaUrl must be present
        boolean hasContent  = request.getContent()  != null && !request.getContent().isBlank();
        boolean hasMediaUrl = request.getMediaUrl() != null && !request.getMediaUrl().isBlank();

        if (!hasContent && !hasMediaUrl) {
            throw new BadRequestException("Message must have content or a media attachment");
        }

        // Validation: mediaType is required when mediaUrl is present
        if (hasMediaUrl && (request.getMediaType() == null || request.getMediaType().isBlank())) {
            throw new BadRequestException("mediaType is required when mediaUrl is provided (IMAGE or FILE)");
        }

        // Resolve mediaType enum safely
        Message.MediaType mediaType = null;
        if (hasMediaUrl) {
            try {
                mediaType = Message.MediaType.valueOf(request.getMediaType().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid mediaType '" + request.getMediaType() + "'. Use IMAGE or FILE");
            }
        }

        Message message = Message.builder()
                .sender(sender)
                .receiver(receiver)
                .content(hasContent ? encryptionService.encrypt(request.getContent()) : null)
                .mediaUrl(hasMediaUrl ? request.getMediaUrl() : null)
                .mediaType(mediaType)
                .delivered(false)
                .deliveredAt(null)
                .read(false)
                .readAt(null)
                .build();

        Message saved = messageRepository.save(message);
        log.debug("Message saved id={} from={} to={} hasMedia={}",
                saved.getId(), sender.getEmail(), receiver.getEmail(), hasMediaUrl);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getHistory(String currentEmail, Long otherUserId) {
        User current = findUserByEmail(currentEmail);
        User other   = findUserById(otherUserId);

        return messageRepository.findConversation(current, other)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getConversations(String currentEmail) {
        User current = findUserByEmail(currentEmail);

        return userRepository.findAll().stream()
                .filter(u -> !u.getId().equals(current.getId()))
                .map(other -> {
                    long unread = messageRepository.countBySenderAndReceiverAndReadFalse(other, current);

                    // Derived query: findTop1By (sender=current,receiver=other) OR (receiver=current,sender=other)
                    List<Message> lastList = messageRepository
                            .findTop1BySenderAndReceiverOrReceiverAndSenderOrderByTimestampDesc(
                                    current, other, current, other);

                    if (!lastList.isEmpty()) {
                        Message last = lastList.get(0);
                        return ConversationResponse.builder()
                                .userId(other.getId())
                                .userName(other.getName())
                                .userEmail(other.getEmail())
                                .userStatus(other.getStatus().name())
                                .lastMessage(encryptionService.decrypt(last.getContent()))
                                .lastMessageTime(last.getTimestamp())
                                .unreadCount(unread)
                                .build();
                    }
                    return ConversationResponse.builder()
                            .userId(other.getId())
                            .userName(other.getName())
                            .userEmail(other.getEmail())
                            .userStatus(other.getStatus().name())
                            .unreadCount(unread)
                            .build();
                })
                .toList();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    public MessageResponse toResponse(Message m) {
        return MessageResponse.builder()
                .id(m.getId())
                .senderId(m.getSender().getId())
                .senderName(m.getSender().getName())
                .senderEmail(m.getSender().getEmail())
                .receiverId(m.getReceiver().getId())
                .receiverName(m.getReceiver().getName())
                .receiverEmail(m.getReceiver().getEmail())
                .content(encryptionService.decrypt(m.getContent()))
                .messageType(m.getMessageType().name())
                .mediaUrl(m.getMediaUrl())
                .mediaType(m.getMediaType() != null ? m.getMediaType().name() : null)
                .timestamp(m.getTimestamp())
                .delivered(m.isDelivered())
                .deliveredAt(m.getDeliveredAt())
                .read(m.isRead())
                .readAt(m.getReadAt())
                .build();
    }
}
