package com.jobquench.controller;

import com.jobquench.dto.PageResponse;
import com.jobquench.dto.StudentDtos.*;
import com.jobquench.service.AccessService;
import com.jobquench.service.StudentService;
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
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {
    private static final Set<String> SORTS = Set.of("id", "registrationNumber", "cgpa", "graduationYear", "profileCompletion", "createdAt", "user.fullName");

    private final StudentService service;
    private final AccessService access;

    @GetMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<StudentSummaryDto> search(@RequestParam(required = false) String q,
                                                  @RequestParam(required = false) Long departmentId,
                                                  @RequestParam(required = false) Integer graduationYear,
                                                  @RequestParam(required = false) Long academicYearId,
                                                  @RequestParam(required = false) Boolean placed,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  @RequestParam(required = false) String sort) {
        return service.search(q, departmentId, graduationYear, academicYearId, placed, PageUtil.of(page, size, sort, SORTS));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentProfileDto me() { return service.getMine(); }

    @PutMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentProfileDto updateMe(@Valid @RequestBody StudentProfileRequest request) {
        return service.update(access.currentStudent().getId(), request);
    }

    @GetMapping("/{id}")
    public StudentProfileDto get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    public StudentProfileDto update(@PathVariable Long id, @Valid @RequestBody StudentProfileRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/eligibility")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public StudentProfileDto eligibility(@PathVariable Long id, @Valid @RequestBody EligibilityUpdateRequest request) {
        return service.setEligibility(id, request);
    }

    @PostMapping(value = "/{id}/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeDto> uploadResume(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.uploadResume(id, file));
    }

    @GetMapping("/{id}/resumes")
    public List<ResumeDto> resumes(@PathVariable Long id) { return service.resumeHistory(id); }

    @GetMapping("/{id}/resume/download")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id, @RequestParam(required = false) Long resumeId) {
        return DownloadResponse.of(service.downloadResume(id, resumeId), false);
    }
}
