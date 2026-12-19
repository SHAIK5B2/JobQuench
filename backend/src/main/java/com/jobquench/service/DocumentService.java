package com.jobquench.service;

import com.jobquench.dto.DocumentDtos.*;
import com.jobquench.dto.FileDownload;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.Document;
import com.jobquench.entity.DocumentVerification;
import com.jobquench.entity.User;
import com.jobquench.entity.enums.DocumentType;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.VerificationStatus;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.ApplicationDocumentRepository;
import com.jobquench.repository.DocumentRepository;
import com.jobquench.repository.DocumentVerificationRepository;
import com.jobquench.security.SecurityUtils;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {
    private final DocumentRepository documents;
    private final DocumentVerificationRepository verifications;
    private final ApplicationDocumentRepository applicationDocuments;
    private final FileStorageService storage;
    private final AccessService access;
    private final NotificationService notifications;
    private final AuditService audit;

    @Transactional
    public DocumentDto upload(MultipartFile file, DocumentType type, String title) {
        User owner = access.currentUser();
        String stored = storage.store(file, "documents/" + owner.getId(), FileStorageService.DOCUMENTS);
        Document d = new Document();
        d.setOwner(owner);
        d.setType(type == null ? DocumentType.OTHER : type);
        d.setTitle(title == null || title.isBlank() ? null : title.trim());
        d.setOriginalName(FileStorageService.sanitizeName(file.getOriginalFilename()));
        d.setStoredName(stored);
        d.setContentType(FileStorageService.contentTypeFor(file.getOriginalFilename()));
        d.setSizeBytes(file.getSize());
        d.setVerificationStatus(VerificationStatus.PENDING);
        d = documents.save(d);
        audit.log("DOCUMENT_UPLOADED", "Document", d.getId(), d.getOriginalName());
        return DocumentDto.from(d);
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> mine() {
        return documents.findByOwnerIdOrderByCreatedAtDesc(SecurityUtils.currentUserId()).stream().map(DocumentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<DocumentDto> search(VerificationStatus status, DocumentType type, String q, Pageable pageable) {
        Specification<Document> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (status != null) ps.add(cb.equal(root.get("verificationStatus"), status));
            if (type != null) ps.add(cb.equal(root.get("type"), type));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                Join<Document, User> owner = root.join("owner");
                ps.add(cb.or(cb.like(cb.lower(owner.get("fullName")), like), cb.like(cb.lower(root.get("originalName")), like),
                        cb.like(cb.lower(root.get("title")), like)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(documents.findAll(spec, pageable), DocumentDto::from);
    }

    @Transactional(readOnly = true)
    public FileDownload download(Long id) {
        Document d = find(id);
        boolean allowed = d.getOwner().getId().equals(SecurityUtils.currentUserId()) || access.isStaff();
        if (!allowed) {
            Long companyId = access.recruiterCompanyIdOrNull();
            allowed = companyId != null && applicationDocuments.existsByDocumentIdAndApplicationJobCompanyId(id, companyId);
        }
        if (!allowed) throw new ForbiddenException("You are not authorised to access this document");
        return new FileDownload(storage.load(d.getStoredName()), d.getOriginalName(), d.getContentType());
    }

    @Transactional
    public void delete(Long id) {
        Document d = find(id);
        if (!d.getOwner().getId().equals(SecurityUtils.currentUserId()) && !SecurityUtils.hasRole(com.jobquench.entity.enums.RoleName.ADMIN)) {
            throw new ForbiddenException("You can only delete your own documents");
        }
        if (applicationDocuments.existsByDocumentId(id)) {
            throw new ConflictException("This document is attached to a job application and cannot be deleted");
        }
        verifications.deleteAll(verifications.findByDocumentIdOrderByCreatedAtDesc(id));
        documents.delete(d);
        storage.delete(d.getStoredName());
        audit.log("DOCUMENT_DELETED", "Document", id, d.getOriginalName());
    }

    @Transactional
    public DocumentDto verify(Long id, VerifyRequest req) {
        Document d = find(id);
        if (req.status() == VerificationStatus.REJECTED && (req.remarks() == null || req.remarks().isBlank())) {
            throw new BadRequestException("Please add remarks when rejecting a document");
        }
        DocumentVerification v = new DocumentVerification();
        v.setDocument(d);
        v.setStatus(req.status());
        v.setRemarks(req.remarks() == null || req.remarks().isBlank() ? null : req.remarks().trim());
        v.setVerifiedBy(access.currentUser());
        verifications.save(v);
        d.setVerificationStatus(req.status());
        documents.save(d);
        notifications.send(d.getOwner(), NotificationType.DOCUMENT, "Document " + req.status().name().toLowerCase(),
                "Your document \"" + d.getOriginalName() + "\" was marked " + req.status()
                        + (v.getRemarks() == null ? "" : ": " + v.getRemarks()), "/student/documents");
        audit.log("DOCUMENT_" + req.status(), "Document", id, v.getRemarks());
        return DocumentDto.from(d);
    }

    @Transactional(readOnly = true)
    public List<VerificationDto> history(Long id) {
        Document d = find(id);
        if (!d.getOwner().getId().equals(SecurityUtils.currentUserId()) && !access.isStaff()) {
            throw new ForbiddenException("Not allowed");
        }
        return verifications.findByDocumentIdOrderByCreatedAtDesc(id).stream().map(VerificationDto::from).toList();
    }

    private Document find(Long id) {
        return documents.findById(id).orElseThrow(() -> new ResourceNotFoundException("Document not found"));
    }
}
