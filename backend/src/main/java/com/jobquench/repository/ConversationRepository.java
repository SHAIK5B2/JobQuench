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

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    @Query("select c from Conversation c where exists (select 1 from ConversationParticipant p1 where p1.conversation = c and p1.user.id = :a) "
            + "and exists (select 1 from ConversationParticipant p2 where p2.conversation = c and p2.user.id = :b) order by c.id asc")
    List<Conversation> findBetween(@Param("a") Long userA, @Param("b") Long userB);
}
