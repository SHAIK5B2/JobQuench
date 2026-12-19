package com.jobquench.service;

import com.jobquench.dto.ChatDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Student <-> alumni messaging persisted in MySQL and delivered in real time over STOMP/WebSocket. */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {
    private final ConversationRepository conversations;
    private final ConversationParticipantRepository participants;
    private final MessageRepository messages;
    private final UserRepository users;
    private final NotificationService notifications;
    private final SimpMessagingTemplate template;

    @Transactional
    public MessageDto send(Long senderId, SendMessageRequest req) {
        User sender = users.findById(senderId).orElseThrow(() -> new ResourceNotFoundException("Sender not found"));
        User recipient = users.findById(req.recipientId()).orElseThrow(() -> new ResourceNotFoundException("Recipient not found"));
        if (sender.getId().equals(recipient.getId())) throw new BadRequestException("You cannot message yourself");
        if (recipient.getStatus() != AccountStatus.ACTIVE) throw new BadRequestException("This user is not available");
        boolean ok = (sender.hasRole(RoleName.STUDENT) && recipient.hasRole(RoleName.ALUMNI))
                || (sender.hasRole(RoleName.ALUMNI) && recipient.hasRole(RoleName.STUDENT));
        if (!ok) throw new ForbiddenException("Messaging is available between students and alumni only");

        Conversation conv = ensureConversation(sender, recipient);
        Message m = new Message();
        m.setConversation(conv);
        m.setSender(sender);
        m.setReceiver(recipient);
        m.setContent(req.content().trim());
        m = messages.save(m);
        conv.setLastMessageAt(m.getCreatedAt());
        conversations.save(conv);

        MessageDto dto = MessageDto.from(m);
        String recipientEmail = recipient.getEmail();
        String senderEmail = sender.getEmail();
        afterCommit(() -> {
            try {
                template.convertAndSendToUser(recipientEmail, "/queue/messages", dto);
                template.convertAndSendToUser(senderEmail, "/queue/messages", dto);
            } catch (Exception e) {
                log.debug("WebSocket push failed: {}", e.getMessage());
            }
        });
        String preview = dto.content().length() > 80 ? dto.content().substring(0, 80) + "..." : dto.content();
        notifications.send(recipient, NotificationType.NEW_MESSAGE, "New message from " + sender.getFullName(), preview, "/chat?c=" + conv.getId());
        return dto;
    }

    @Transactional
    public Conversation ensureConversation(User a, User b) {
        List<Conversation> found = conversations.findBetween(a.getId(), b.getId());
        if (!found.isEmpty()) return found.get(0);
        Conversation c = conversations.save(new Conversation());
        for (User u : List.of(a, b)) {
            ConversationParticipant p = new ConversationParticipant();
            p.setConversation(c);
            p.setUser(u);
            participants.save(p);
        }
        return c;
    }

    @Transactional(readOnly = true)
    public List<ConversationDto> conversations(Long userId) {
        List<ConversationDto> result = new ArrayList<>();
        for (ConversationParticipant mine : participants.findByUserId(userId)) {
            Conversation c = mine.getConversation();
            User other = participants.findByConversationId(c.getId()).stream().map(ConversationParticipant::getUser)
                    .filter(u -> !u.getId().equals(userId)).findFirst().orElse(null);
            if (other == null) continue;
            Message last = messages.findFirstByConversationIdOrderByCreatedAtDescIdDesc(c.getId()).orElse(null);
            result.add(new ConversationDto(c.getId(), other.getId(), other.getFullName(),
                    other.primaryRole() == null ? null : other.primaryRole().name(), last == null ? null : last.getContent(),
                    last == null ? c.getCreatedAt() : last.getCreatedAt(), messages.countByConversationIdAndReceiverIdAndReadFalse(c.getId(), userId)));
        }
        result.sort(Comparator.comparing(ConversationDto::lastMessageAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    /** Returns one page of history (oldest first within the page) and marks the caller's unread messages as read. */
    @Transactional
    public PageResponse<MessageDto> history(Long userId, Long conversationId, int page, int size) {
        requireParticipant(userId, conversationId);
        markRead(userId, conversationId);
        var p = messages.findByConversationId(conversationId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        List<MessageDto> content = new ArrayList<>(p.getContent().stream().map(MessageDto::from).toList());
        java.util.Collections.reverse(content);
        return new PageResponse<>(content, p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    @Transactional
    public int markRead(Long userId, Long conversationId) {
        requireParticipant(userId, conversationId);
        List<Message> unread = messages.findByConversationIdAndReceiverIdAndReadFalse(conversationId, userId);
        if (unread.isEmpty()) return 0;
        LocalDateTime now = LocalDateTime.now();
        for (Message m : unread) {
            m.setRead(true);
            m.setReadAt(now);
        }
        messages.saveAll(unread);
        User sender = unread.get(0).getSender();
        ReadReceipt receipt = new ReadReceipt(conversationId, userId, now);
        afterCommit(() -> {
            try {
                template.convertAndSendToUser(sender.getEmail(), "/queue/read-receipts", receipt);
            } catch (Exception e) {
                log.debug("WebSocket push failed: {}", e.getMessage());
            }
        });
        return unread.size();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) { return messages.countByReceiverIdAndReadFalse(userId); }

    private void requireParticipant(Long userId, Long conversationId) {
        if (!conversations.existsById(conversationId)) throw new ResourceNotFoundException("Conversation not found");
        if (!participants.existsByConversationIdAndUserId(conversationId, userId)) {
            throw new ForbiddenException("You are not part of this conversation");
        }
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() { action.run(); }
            });
        } else {
            action.run();
        }
    }
}
