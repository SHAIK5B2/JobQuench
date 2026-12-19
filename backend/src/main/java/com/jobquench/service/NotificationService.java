package com.jobquench.service;

import com.jobquench.dto.NotificationDto;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.Notification;
import com.jobquench.entity.User;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.NotificationRepository;
import com.jobquench.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository repository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailService emailService;

    /**
     * Stores an in-app notification, pushes it over WebSocket, and e-mails it
     * after the surrounding transaction commits.
     */
    @Transactional
    public Notification send(User user, NotificationType type, String title, String message, String link) {
        if (user == null) {
            log.warn("Skipped notification because User was null (type={}, title={})", type, title);
            return null;
        }

        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(truncate(title, 200));
        n.setMessage(message != null ? truncate(message, 1000) : null);
        n.setLink(link);

        Notification saved = repository.save(n);
        NotificationDto dto = NotificationDto.from(saved);

        String email = user.getEmail() != null ? user.getEmail().trim() : null;
        boolean hasEmail = email != null && !email.isBlank();
        // Chat messages are in-app only; everything else is mailed unless the user opted out.
        boolean shouldMail = hasEmail
                && user.isEmailNotificationsEnabled()
                && type != NotificationType.NEW_MESSAGE;

        log.info(
                "Queued notification -> userId={}, email={}, status={}, emailEnabled={}, type={}, shouldMail={}",
                user.getId(),
                email,
                user.getStatus(),
                user.isEmailNotificationsEnabled(),
                type,
                shouldMail
        );

        afterCommit(() -> {
            if (hasEmail) {
                try {
                    messagingTemplate.convertAndSendToUser(email, "/queue/notifications", dto);
                } catch (Exception e) {
                    log.debug("WebSocket push failed for {}: {}", email, e.getMessage());
                }
            }

            if (shouldMail) {
                try {
                    emailService.sendNotification(
                            email,
                            "[JobQuench] " + (title != null ? title : ""),
                            message == null ? "" : message,
                            link
                    );
                } catch (Exception e) {
                    log.error("Failed sending notification email to {}: {}", email, e.getMessage(), e);
                }
            }
        });

        return saved;
    }

    @Transactional
    public void sendToAll(Collection<User> users, NotificationType type, String title, String message, String link) {
        if (users == null || users.isEmpty()) {
            log.warn("sendToAll called with empty user collection (type={}, title={})", type, title);
            return;
        }
        for (User u : users) {
            send(u, type, title, message, link);
        }
    }

    @Transactional
    public void sendToRole(RoleName role, NotificationType type, String title, String message, String link) {
        List<User> matchingRole = userRepository.findByRoles_Name(role);
        List<User> activeUsers = matchingRole.stream()
                .filter(u -> u.getStatus() == AccountStatus.ACTIVE)
                .toList();

        log.info(
                "sendToRole(role={}) -> totalInRole={}, activeCount={}",
                role,
                matchingRole.size(),
                activeUsers.size()
        );

        sendToAll(activeUsers, type, title, message, link);
    }

    @Transactional
    public int broadcast(String role, String title, String message) {
        List<User> targets;
        if (role == null || role.isBlank() || role.equalsIgnoreCase("ALL")) {
            targets = userRepository.findAll().stream()
                    .filter(u -> u.getStatus() == AccountStatus.ACTIVE)
                    .toList();
        } else {
            RoleName r;
            try {
                r = RoleName.valueOf(role.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Unknown role: " + role);
            }
            targets = userRepository.findByRoles_Name(r).stream()
                    .filter(u -> u.getStatus() == AccountStatus.ACTIVE)
                    .toList();
        }

        log.info("broadcast(role={}) -> targetCount={}", role, targets.size());
        sendToAll(targets, NotificationType.SYSTEM, title, message, null);
        return targets.size();
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDto> list(Long userId, boolean unreadOnly, Pageable pageable) {
        var page = unreadOnly
                ? repository.findByUserIdAndReadFalse(userId, pageable)
                : repository.findByUserId(userId, pageable);
        return PageResponse.of(page, NotificationDto::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDto markRead(Long userId, Long id) {
        Notification n = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        n.setRead(true);
        return NotificationDto.from(repository.save(n));
    }

    @Transactional
    public int markAllRead(Long userId) {
        return repository.markAllRead(userId);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Notification n = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        repository.delete(n);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}