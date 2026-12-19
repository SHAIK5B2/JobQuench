package com.jobquench.repository;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {
    Page<Message> findByConversationId(Long conversationId, Pageable pageable);
    List<Message> findByConversationIdAndReceiverIdAndReadFalse(Long conversationId, Long receiverId);
    long countByReceiverIdAndReadFalse(Long receiverId);
    long countByConversationIdAndReceiverIdAndReadFalse(Long conversationId, Long receiverId);
    Optional<Message> findFirstByConversationIdOrderByCreatedAtDescIdDesc(Long conversationId);
}
