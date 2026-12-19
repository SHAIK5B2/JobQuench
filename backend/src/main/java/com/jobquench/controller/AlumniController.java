package com.jobquench.controller;

import com.jobquench.dto.AlumniDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.service.AlumniService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AlumniController {
    private static final Set<String> SORTS = Set.of("id", "graduationYear", "currentCompany", "experienceYears", "user.fullName");
    private final AlumniService service;

    @GetMapping("/alumni")
    public PageResponse<AlumniDto> search(@RequestParam(required = false) String q, @RequestParam(required = false) String company,
                                          @RequestParam(required = false) String industry, @RequestParam(required = false) String jobRole,
                                          @RequestParam(required = false) Long departmentId, @RequestParam(required = false) Integer graduationYear,
                                          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size,
                                          @RequestParam(required = false) String sort) {
        return service.search(q, company, industry, jobRole, departmentId, graduationYear,
                PageUtil.of(page, size, sort, "user.fullName", Sort.Direction.ASC, SORTS));
    }

    @GetMapping("/alumni/filters")
    public AlumniFilters filters() { return service.filters(); }

    @GetMapping("/alumni/me")
    @PreAuthorize("hasRole('ALUMNI')")
    public AlumniDto me() { return service.mine(); }

    @PutMapping("/alumni/me")
    @PreAuthorize("hasRole('ALUMNI')")
    public AlumniDto updateMe(@Valid @RequestBody AlumniRequest request) { return service.updateMine(request); }

    @GetMapping("/alumni/opportunities")
    public List<OpportunityDto> opportunities() { return service.opportunities(); }

    @PostMapping("/alumni/opportunities")
    @PreAuthorize("hasRole('ALUMNI')")
    public ResponseEntity<OpportunityDto> addOpportunity(@Valid @RequestBody OpportunityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addOpportunity(request));
    }

    @DeleteMapping("/alumni/opportunities/{id}")
    @PreAuthorize("hasAnyRole('ALUMNI','PLACEMENT_OFFICER','ADMIN')")
    public MessageResponse deleteOpportunity(@PathVariable Long id) {
        service.deleteOpportunity(id);
        return new MessageResponse("Opportunity deleted");
    }

    @GetMapping("/alumni/{id}")
    public AlumniDto get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/alumni/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public AlumniDto update(@PathVariable Long id, @Valid @RequestBody AlumniRequest request) { return service.updateById(id, request); }

    // ---- mentorship
    @PostMapping("/mentorship")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<MentorshipDto> request(@Valid @RequestBody MentorshipCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.requestMentorship(request));
    }

    @GetMapping("/mentorship/my")
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
    public List<MentorshipDto> my() { return service.myMentorships(); }

    @PutMapping("/mentorship/{id}/respond")
    @PreAuthorize("hasRole('ALUMNI')")
    public MentorshipDto respond(@PathVariable Long id, @Valid @RequestBody MentorshipRespondRequest request) {
        return service.respond(id, request);
    }

    @DeleteMapping("/mentorship/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public MentorshipDto cancel(@PathVariable Long id) { return service.cancel(id); }
}
