package com.jobquench.dto;

import com.jobquench.entity.Document;
import com.jobquench.entity.DocumentVerification;
import com.jobquench.entity.enums.DocumentType;
import com.jobquench.entity.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class DocumentDtos {
    private DocumentDtos() { }

    public record DocumentDto(Long id, Long ownerId, String ownerName, String ownerEmail, DocumentType type, String title,
                              String originalName, long sizeBytes, VerificationStatus verificationStatus, LocalDateTime uploadedAt) {
        public static DocumentDto from(Document d) {
            return new DocumentDto(d.getId(), d.getOwner().getId(), d.getOwner().getFullName(), d.getOwner().getEmail(), d.getType(),
                    d.getTitle(), d.getOriginalName(), d.getSizeBytes(), d.getVerificationStatus(), d.getCreatedAt());
        }
    }

    public record VerifyRequest(@NotNull VerificationStatus status, @Size(max = 500) String remarks) {
    }

    public record VerificationDto(Long id, VerificationStatus status, String remarks, String verifiedBy, LocalDateTime verifiedAt) {
        public static VerificationDto from(DocumentVerification v) {
            return new VerificationDto(v.getId(), v.getStatus(), v.getRemarks(), v.getVerifiedBy().getFullName(), v.getCreatedAt());
        }
    }
}
