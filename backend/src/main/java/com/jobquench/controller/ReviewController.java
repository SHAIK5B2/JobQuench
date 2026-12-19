package com.jobquench.controller;

import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.dto.ReviewDtos.*;
import com.jobquench.service.ReviewService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService service;

    @GetMapping
    public PageResponse<ReviewDto> list(@RequestParam(required = false) Long companyId, @RequestParam(required = false) String jobRole,
                                        @RequestParam(required = false) Boolean interviewOnly,
                                        @RequestParam(defaultValue = "false") boolean moderation,
                                        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return service.list(companyId, jobRole, interviewOnly, moderation, PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt", "rating")));
    }

    @GetMapping("/company/{companyId}/summary")
    public RatingSummary summary(@PathVariable Long companyId) { return service.summary(companyId); }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
    public ResponseEntity<ReviewDto> create(@Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
    public ReviewDto update(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Review deleted");
    }

    @PostMapping("/{id}/report")
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI','RECRUITER')")
    public ReviewDto report(@PathVariable Long id) { return service.flag(id); }

    @PostMapping("/{id}/moderate")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ReviewDto moderate(@PathVariable Long id, @Valid @RequestBody ModerateRequest request) { return service.moderate(id, request); }
}
