package com.jobquench.dto;

import com.jobquench.entity.Notification;
import com.jobquench.entity.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record NotificationDto(Long id, NotificationType type, String title, String message, String link, boolean read,
                              LocalDateTime createdAt) {
    public static NotificationDto from(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getLink(), n.isRead(), n.getCreatedAt());
    }

    public record BroadcastRequest(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 1000) String message,
                                   String role) {
    }
}
