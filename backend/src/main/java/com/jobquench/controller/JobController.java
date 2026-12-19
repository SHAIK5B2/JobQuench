package com.jobquench.controller;

import com.jobquench.dto.EligibilityResult;
import com.jobquench.dto.JobDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.EmploymentType;
import com.jobquench.entity.enums.JobStatus;
import com.jobquench.service.JobService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {
    private static final Set<String> SORTS = Set.of("id", "title", "createdAt", "applicationDeadline", "salaryPackage", "status");
    private final JobService service;

    @GetMapping
    public PageResponse<JobDto> list(@RequestParam(required = false) String q, @RequestParam(required = false) JobStatus status,
                                     @RequestParam(required = false) Long companyId, @RequestParam(required = false) String location,
                                     @RequestParam(required = false) EmploymentType employmentType,
                                     @RequestParam(required = false) Long departmentId,
                                     @RequestParam(required = false) Boolean eligibleOnly,
                                     @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                     @RequestParam(required = false) String sort) {
        JobService.Filter filter = new JobService.Filter(q, status, companyId, location, employmentType, departmentId, eligibleOnly);
        return service.list(filter, page, size, sort, PageUtil.of(page, size, sort, SORTS));
    }

    @GetMapping("/recommended")
    @PreAuthorize("hasRole('STUDENT')")
    public List<JobDto> recommended(@RequestParam(defaultValue = "6") int limit) { return service.recommended(limit); }

    @GetMapping("/{id}")
    public JobDto get(@PathVariable Long id) { return service.get(id); }

    @GetMapping("/{id}/eligibility")
    @PreAuthorize("hasRole('STUDENT')")
    public EligibilityResult eligibility(@PathVariable Long id) { return service.eligibility(id); }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<JobDto> create(@Valid @RequestBody JobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public JobDto update(@PathVariable Long id, @Valid @RequestBody JobRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Job deleted");
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public JobDto submit(@PathVariable Long id) { return service.submit(id); }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public JobDto approve(@PathVariable Long id, @RequestBody(required = false) @Valid ReviewRequest request) {
        return service.approve(id, request);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public JobDto reject(@PathVariable Long id, @RequestBody @Valid ReviewRequest request) { return service.reject(id, request); }

    @PostMapping("/{id}/open")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public JobDto open(@PathVariable Long id) { return service.open(id); }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public JobDto close(@PathVariable Long id) { return service.close(id); }
}
