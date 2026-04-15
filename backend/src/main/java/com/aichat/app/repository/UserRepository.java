package com.aichat.app.repository;

import com.aichat.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByChatId(String chatId);
    boolean existsByEmail(String email);
    boolean existsByChatId(String chatId);
}
