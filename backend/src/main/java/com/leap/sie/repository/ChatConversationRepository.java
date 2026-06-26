package com.leap.sie.repository;

import com.leap.sie.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, String> {

    /** One continuous conversation per student. */
    Optional<ChatConversation> findByStudentId(String studentId);
}
