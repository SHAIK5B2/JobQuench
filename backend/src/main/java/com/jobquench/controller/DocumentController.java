package com.jobquench.controller;

import com.jobquench.dto.DocumentDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.DocumentType;
import com.jobquench.entity.enums.VerificationStatus;
import com.jobquench.service.DocumentService;
import com.jobquench.util.DownloadResponse;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {
    private final DocumentService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentDto> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(defaultValue = "OTHER") DocumentType type,
                                              @RequestParam(required = false) String title) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.upload(file, type, title));
    }

    @GetMapping("/my")
    public List<DocumentDto> mine() { return service.mine(); }

    @GetMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<DocumentDto> search(@RequestParam(required = false) VerificationStatus status,
                                            @RequestParam(required = false) DocumentType type,
                                            @RequestParam(required = false) String q,
                                            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return service.search(status, type, q, PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt")));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        return DownloadResponse.of(service.download(id), false);
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Document deleted");
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public DocumentDto verify(@PathVariable Long id, @Valid @RequestBody VerifyRequest request) {
        return service.verify(id, request);
    }

    @GetMapping("/{id}/verifications")
    public List<VerificationDto> history(@PathVariable Long id) { return service.history(id); }
}
