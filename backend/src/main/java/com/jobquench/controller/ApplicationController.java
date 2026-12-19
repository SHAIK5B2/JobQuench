package com.jobquench.controller;

import com.jobquench.dto.ApplicationDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.ApplicationStatus;
import com.jobquench.service.ApplicationService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {
    private static final Set<String> SORTS = Set.of("id", "appliedAt", "status", "matchPercentage", "student.cgpa", "updatedAt");
    private final ApplicationService service;

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApplicationDto> apply(@Valid @RequestBody ApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.apply(request));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public PageResponse<ApplicationDto> mine(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) String sort) {
        return service.mine(PageUtil.of(page, size, sort, "appliedAt", org.springframework.data.domain.Sort.Direction.DESC, SORTS));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<ApplicationDto> search(@RequestParam(required = false) String q, @RequestParam(required = false) ApplicationStatus status,
                                               @RequestParam(required = false) Long jobId, @RequestParam(required = false) Long companyId,
                                               @RequestParam(required = false) Long departmentId,
                                               @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(required = false) String sort) {
        ApplicationService.Filter f = new ApplicationService.Filter(q, status, jobId, companyId, departmentId, null, null, null);
        return service.search(f, PageUtil.of(page, size, sort, "appliedAt", org.springframework.data.domain.Sort.Direction.DESC, SORTS));
    }

    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<ApplicationDto> forJob(@PathVariable Long jobId, @RequestParam(required = false) String q,
                                               @RequestParam(required = false) ApplicationStatus status,
                                               @RequestParam(required = false) Long departmentId,
                                               @RequestParam(required = false) BigDecimal minCgpa,
                                               @RequestParam(required = false) Integer maxBacklogs,
                                               @RequestParam(required = false) String skill,
                                               @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(required = false) String sort) {
        ApplicationService.Filter f = new ApplicationService.Filter(q, status, jobId, null, departmentId, minCgpa, maxBacklogs, skill);
        return service.forJob(jobId, f, PageUtil.of(page, size, sort, "matchPercentage", org.springframework.data.domain.Sort.Direction.DESC, SORTS));
    }

    @PostMapping("/job/{jobId}/notify")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public Map<String, Integer> notifyApplicants(@PathVariable Long jobId, @Valid @RequestBody NotifyApplicantsRequest request) {
        return Map.of("notified", service.notifyApplicants(jobId, request));
    }

    @GetMapping("/{id}")
    public ApplicationDetailDto detail(@PathVariable Long id) { return service.detail(id); }

    @GetMapping("/{id}/history")
    public List<HistoryDto> history(@PathVariable Long id) { return service.history(id); }

    @PutMapping("/{id}/status")
    public ApplicationDto updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        return service.updateStatus(id, request);
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationDto withdraw(@PathVariable Long id) { return service.withdraw(id); }
}
