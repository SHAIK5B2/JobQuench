package com.jobquench.controller;

import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.dto.PlacementDtos.*;
import com.jobquench.dto.StudentDtos.StudentSummaryDto;
import com.jobquench.entity.enums.PlacementStatus;
import com.jobquench.service.PlacementService;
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
@RequestMapping("/api/placements")
@RequiredArgsConstructor
public class PlacementController {
    private static final Set<String> SORTS = Set.of("id", "offerDate", "joiningDate", "salaryPackage", "status", "createdAt", "jobRole");
    private static final Set<String> STUDENT_SORTS = Set.of("id", "cgpa", "graduationYear", "registrationNumber", "user.fullName");
    private final PlacementService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<PlacementDto> search(@RequestParam(required = false) String q, @RequestParam(required = false) PlacementStatus status,
                                             @RequestParam(required = false) Long departmentId, @RequestParam(required = false) Long companyId,
                                             @RequestParam(required = false) Long academicYearId,
                                             @RequestParam(required = false) Integer graduationYear,
                                             @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) String sort) {
        return service.search(q, status, departmentId, companyId, academicYearId, graduationYear, PageUtil.of(page, size, sort, SORTS));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<PlacementDto> mine() { return service.mine(); }

    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<StudentSummaryDto> students(@RequestParam(defaultValue = "PLACED") String state, @RequestParam(required = false) String q,
                                                    @RequestParam(required = false) Long departmentId,
                                                    @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String sort) {
        return service.studentsByState(state, q, departmentId, PageUtil.of(page, size, sort, STUDENT_SORTS));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<PlacementDto> create(@Valid @RequestBody PlacementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PlacementDto update(@PathVariable Long id, @Valid @RequestBody PlacementRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Placement record deleted");
    }
}
