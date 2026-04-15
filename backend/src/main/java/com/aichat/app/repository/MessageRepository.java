package com.aichat.app.repository;

import com.aichat.app.entity.Message;
import com.aichat.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    // Full conversation between two users, ordered oldest first
    @Query("""
        SELECT m FROM Message m
        WHERE (m.sender = :a AND m.receiver = :b)
           OR (m.sender = :b AND m.receiver = :a)
        ORDER BY m.timestamp ASC
        """)
    List<Message> findConversation(@Param("a") User a, @Param("b") User b);

    // Count unread messages sent TO the current user FROM a specific user
    long countBySenderAndReceiverAndReadFalse(User sender, User receiver);

    // Latest message between two users — portable derived query
    List<Message> findTop1BySenderAndReceiverOrReceiverAndSenderOrderByTimestampDesc(
            User senderA, User receiverA, User receiverB, User senderB);

    // Fetch message only if the given user is the receiver — used for ownership check
    Optional<Message> findByIdAndReceiver(Long id, User receiver);

    // All unread messages sent by `sender` to `receiver` — used for bulk read
    List<Message> findBySenderAndReceiverAndReadFalse(User sender, User receiver);

    // Bulk-mark a set of messages as read in one UPDATE statement
    @Modifying
    @Query("""
        UPDATE Message m
        SET m.read = true, m.readAt = :readAt,
            m.delivered = true, m.deliveredAt = CASE WHEN m.deliveredAt IS NULL THEN :readAt ELSE m.deliveredAt END
        WHERE m.id IN :ids
        """)
    void markAllRead(@Param("ids") List<Long> ids, @Param("readAt") LocalDateTime readAt);
}
