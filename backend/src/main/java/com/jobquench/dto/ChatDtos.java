package com.jobquench.dto;

import com.jobquench.entity.Message;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ChatDtos {
    private ChatDtos() { }

    public record SendMessageRequest(@NotNull Long recipientId, @NotBlank @Size(max = 2000) String content) {
    }

    public record MessageDto(Long id, Long conversationId, Long senderId, String senderName, Long receiverId, String content,
                             boolean read, LocalDateTime readAt, LocalDateTime sentAt) {
        public static MessageDto from(Message m) {
            return new MessageDto(m.getId(), m.getConversation().getId(), m.getSender().getId(), m.getSender().getFullName(),
                    m.getReceiver().getId(), m.getContent(), m.isRead(), m.getReadAt(), m.getCreatedAt());
        }
    }

    public record ConversationDto(Long id, Long otherUserId, String otherUserName, String otherUserRole, String lastMessage,
                                  LocalDateTime lastMessageAt, long unreadCount) {
    }

    public record ReadReceipt(Long conversationId, Long readerId, LocalDateTime readAt) {
    }
}
