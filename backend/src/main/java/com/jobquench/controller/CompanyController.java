package com.jobquench.controller;

import com.jobquench.dto.CompanyDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.CompanyStatus;
import com.jobquench.service.CompanyService;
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
@RequestMapping("/api")
@RequiredArgsConstructor
public class CompanyController {
    private static final Set<String> SORTS = Set.of("id", "name", "industry", "location", "status", "createdAt");
    private final CompanyService service;

    @GetMapping("/companies")
    public PageResponse<CompanyDto> list(@RequestParam(required = false) String q, @RequestParam(required = false) CompanyStatus status,
                                         @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                         @RequestParam(required = false) String sort) {
        return service.list(q, status, PageUtil.of(page, size, sort, "name", org.springframework.data.domain.Sort.Direction.ASC, SORTS));
    }

    @GetMapping("/companies/my")
    @PreAuthorize("hasRole('RECRUITER')")
    public CompanyDto mine() { return service.mine(); }

    @GetMapping("/companies/{id}")
    public CompanyDto get(@PathVariable Long id) { return service.get(id); }

    @PostMapping("/companies")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<CompanyDto> create(@Valid @RequestBody CompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/companies/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public CompanyDto update(@PathVariable Long id, @Valid @RequestBody CompanyRequest request) {
        return service.update(id, request);
    }

    @PostMapping(value = "/companies/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public CompanyDto uploadLogo(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return service.uploadLogo(id, file);
    }

    @GetMapping("/companies/{id}/logo")
    public ResponseEntity<Resource> logo(@PathVariable Long id) {
        return DownloadResponse.of(service.logo(id), true);
    }

    @PostMapping("/companies/{id}/verify")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public CompanyDto verify(@PathVariable Long id, @Valid @RequestBody VerifyCompanyRequest request) {
        return service.verify(id, request);
    }

    @DeleteMapping("/companies/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Company deleted");
    }

    @GetMapping("/companies/{id}/stats")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public CompanyStatsDto stats(@PathVariable Long id) { return service.stats(id); }

    @GetMapping("/companies/{id}/recruiters")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public List<RecruiterDto> companyRecruiters(@PathVariable Long id) { return service.companyRecruiters(id); }

    // ---- recruiter account management (placement officers / admins)
    @GetMapping("/recruiters")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<RecruiterDto> recruiters(@RequestParam(required = false) String q, @RequestParam(required = false) Long companyId,
                                                 @RequestParam(required = false) Boolean unassigned,
                                                 @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return service.listRecruiters(q, companyId, unassigned, PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt", "id")));
    }

    @PutMapping("/recruiters/{id}/company")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public RecruiterDto assign(@PathVariable Long id, @RequestBody AssignRecruiterRequest request) {
        return service.assignRecruiter(id, request.companyId());
    }

    @PatchMapping("/recruiters/{id}/status")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public RecruiterDto status(@PathVariable Long id, @Valid @RequestBody RecruiterStatusRequest request) {
        return service.setRecruiterStatus(id, request.status());
    }
}
