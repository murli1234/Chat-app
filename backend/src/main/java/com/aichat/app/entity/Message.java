package com.aichat.app.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "messages", indexes = {
    @Index(name = "idx_msg_sender",   columnList = "sender_id"),
    @Index(name = "idx_msg_receiver", columnList = "receiver_id"),
    @Index(name = "idx_msg_timestamp",columnList = "timestamp")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;

    @Column(columnDefinition = "TEXT")
    private String content;   // nullable at DB level via ddl-auto; enforced in service

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private MessageType messageType = MessageType.TEXT;

    // Phase 4: media attachment fields (both nullable — text-only messages leave these null)
    @Column
    private String mediaUrl;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private MediaType mediaType;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    @Builder.Default
    private boolean delivered = false;

    // Set when delivered flips to true
    @Column
    private LocalDateTime deliveredAt;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean read = false;

    // Set when read flips to true; only valid when read=true
    @Column
    private LocalDateTime readAt;

    public enum MessageType {
        TEXT
    }

    public enum MediaType {
        IMAGE, FILE
    }
}
