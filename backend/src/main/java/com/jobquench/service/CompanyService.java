package com.jobquench.service;

import com.jobquench.dto.CompanyDtos.*;
import com.jobquench.dto.FileDownload;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyService {
    static final List<ApplicationStatus> SHORTLISTED_PLUS = List.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW_SCHEDULED,
            ApplicationStatus.SELECTED, ApplicationStatus.OFFERED, ApplicationStatus.ACCEPTED);
    static final List<ApplicationStatus> SELECTED_PLUS = List.of(ApplicationStatus.SELECTED, ApplicationStatus.OFFERED, ApplicationStatus.ACCEPTED);
    static final List<PlacementStatus> PLACED = List.of(PlacementStatus.ACCEPTED, PlacementStatus.JOINED);

    private final CompanyRepository companies;
    private final RecruiterProfileRepository recruiters;
    private final JobRepository jobs;
    private final JobApplicationRepository applications;
    private final PlacementRecordRepository placements;
    private final FileStorageService storage;
    private final AccessService access;
    private final NotificationService notifications;
    private final AuditService audit;

    // ------------------------------------------------------------------ companies
    @Transactional(readOnly = true)
    public PageResponse<CompanyDto> list(String q, CompanyStatus status, Pageable pageable) {
        boolean staff = access.isStaff();
        Long ownId = access.recruiterCompanyIdOrNull();
        Specification<Company> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("name")), like), cb.like(cb.lower(root.get("industry")), like),
                        cb.like(cb.lower(root.get("location")), like)));
            }
            if (status != null) ps.add(cb.equal(root.get("status"), status));
            if (!staff) {
                Predicate approved = cb.equal(root.get("status"), CompanyStatus.APPROVED);
                ps.add(ownId == null ? approved : cb.or(approved, cb.equal(root.get("id"), ownId)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(companies.findAll(spec, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public CompanyDto get(Long id) {
        Company c = find(id);
        if (!access.isStaff() && c.getStatus() != CompanyStatus.APPROVED) {
            Long own = access.recruiterCompanyIdOrNull();
            if (own == null || !own.equals(id)) throw new ResourceNotFoundException("Company not found");
        }
        return toDto(c);
    }

    @Transactional(readOnly = true)
    public CompanyDto mine() {
        Long id = access.recruiterCompanyIdOrNull();
        if (id == null) throw new ResourceNotFoundException("No company profile is linked to your account yet");
        return toDto(find(id));
    }

    @Transactional
    public CompanyDto create(CompanyRequest req) {
        if (companies.existsByNameIgnoreCase(req.name().trim())) throw new ConflictException("A company with this name already exists");
        Company c = new Company();
        apply(c, req);
        if (access.isStaff()) {
            c.setStatus(CompanyStatus.APPROVED);
            c.setVerifiedAt(java.time.LocalDateTime.now());
            c = companies.save(c);
        } else {
            RecruiterProfile r = access.currentRecruiter();
            if (r.getCompany() != null) throw new ConflictException("Your account is already linked to a company");
            c.setStatus(CompanyStatus.PENDING);
            c = companies.save(c);
            r.setCompany(c);
            recruiters.save(r);
            notifications.sendToRole(RoleName.PLACEMENT_OFFICER, NotificationType.COMPANY, "Company awaiting verification",
                    c.getName() + " has submitted its profile for verification.", "/officer/companies");
        }
        audit.log("COMPANY_CREATED", "Company", c.getId(), c.getName());
        return toDto(c);
    }

    @Transactional
    public CompanyDto update(Long id, CompanyRequest req) {
        Company c = find(id);
        access.requireCompanyAccess(c);
        if (!c.getName().equalsIgnoreCase(req.name().trim()) && companies.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("A company with this name already exists");
        }
        apply(c, req);
        companies.save(c);
        audit.log("COMPANY_UPDATED", "Company", c.getId(), c.getName());
        return toDto(c);
    }

    @Transactional
    public CompanyDto uploadLogo(Long id, MultipartFile file) {
        Company c = find(id);
        access.requireCompanyAccess(c);
        String stored = storage.store(file, "logos/" + id, FileStorageService.IMAGES);
        if (c.getLogoPath() != null) storage.delete(c.getLogoPath());
        c.setLogoPath(stored);
        companies.save(c);
        audit.log("COMPANY_LOGO_UPLOADED", "Company", id, null);
        return toDto(c);
    }

    @Transactional(readOnly = true)
    public FileDownload logo(Long id) {
        Company c = find(id);
        if (c.getLogoPath() == null) throw new ResourceNotFoundException("No logo");
        return new FileDownload(storage.load(c.getLogoPath()), "logo-" + id, FileStorageService.contentTypeFor(c.getLogoPath()));
    }

    @Transactional
    public CompanyDto verify(Long id, VerifyCompanyRequest req) {
        Company c = find(id);
        if (!req.approved() && (req.remarks() == null || req.remarks().isBlank())) {
            throw new BadRequestException("Please add remarks when rejecting a company");
        }
        c.setStatus(req.approved() ? CompanyStatus.APPROVED : CompanyStatus.REJECTED);
        c.setVerificationRemarks(req.remarks() == null || req.remarks().isBlank() ? null : req.remarks().trim());
        c.setVerifiedAt(java.time.LocalDateTime.now());
        companies.save(c);
        for (RecruiterProfile r : recruiters.findByCompanyId(id)) {
            notifications.send(r.getUser(), NotificationType.COMPANY, "Company " + (req.approved() ? "approved" : "rejected"),
                    c.getName() + (req.approved() ? " has been verified. You can now publish job postings."
                            : " was rejected" + (c.getVerificationRemarks() == null ? "." : ": " + c.getVerificationRemarks())), "/recruiter/company");
        }
        audit.log(req.approved() ? "COMPANY_APPROVED" : "COMPANY_REJECTED", "Company", id, c.getVerificationRemarks());
        return toDto(c);
    }

    @Transactional
    public void delete(Long id) {
        Company c = find(id);
        if (jobs.countByCompanyId(id) > 0 || placements.countByCompanyId(id) > 0) {
            throw new ConflictException("This company has job postings or placement records and cannot be deleted");
        }
        for (RecruiterProfile r : recruiters.findByCompanyId(id)) {
            r.setCompany(null);
            recruiters.save(r);
        }
        if (c.getLogoPath() != null) storage.delete(c.getLogoPath());
        companies.delete(c);
        audit.log("COMPANY_DELETED", "Company", id, c.getName());
    }

    @Transactional(readOnly = true)
    public CompanyStatsDto stats(Long id) {
        Company c = find(id);
        access.requireCompanyAccess(c);
        long totalJobs = jobs.countByCompanyId(id);
        long open = jobs.countByCompanyIdAndStatus(id, JobStatus.OPEN);
        List<PlacementRecord> placed = placements.findAll((root, q, cb) -> cb.and(cb.equal(root.get("company").get("id"), id),
                root.get("status").in(PLACED)));
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal max = null;
        int n = 0;
        for (PlacementRecord p : placed) {
            if (p.getSalaryPackage() == null) continue;
            sum = sum.add(p.getSalaryPackage());
            n++;
            if (max == null || p.getSalaryPackage().compareTo(max) > 0) max = p.getSalaryPackage();
        }
        BigDecimal avg = n == 0 ? BigDecimal.ZERO : sum.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
        List<JobHistoryItem> history = jobs.findByCompanyIdOrderByCreatedAtDesc(id).stream().map(j -> new JobHistoryItem(j.getId(), j.getTitle(),
                j.getStatus(), applications.countByJobId(j.getId()),
                placed.stream().filter(p -> p.getJob() != null && p.getJob().getId().equals(j.getId())).count(), j.getCreatedAt())).toList();
        return new CompanyStatsDto(id, c.getName(), totalJobs, open, applications.countByJobCompanyId(id),
                applications.countByJobCompanyIdAndStatusIn(id, SHORTLISTED_PLUS), applications.countByJobCompanyIdAndStatusIn(id, SELECTED_PLUS),
                placed.size(), avg, max == null ? BigDecimal.ZERO : max, recruiters.countByCompanyId(id), history);
    }

    // ------------------------------------------------------------------ recruiters
    @Transactional(readOnly = true)
    public PageResponse<RecruiterDto> listRecruiters(String q, Long companyId, Boolean unassigned, Pageable pageable) {
        Specification<RecruiterProfile> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<RecruiterProfile, User> user = root.join("user");
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(user.get("fullName")), like), cb.like(cb.lower(user.get("email")), like)));
            }
            if (companyId != null) ps.add(cb.equal(root.get("company").get("id"), companyId));
            if (Boolean.TRUE.equals(unassigned)) ps.add(cb.isNull(root.get("company")));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(recruiters.findAll(spec, pageable), RecruiterDto::from);
    }

    @Transactional(readOnly = true)
    public List<RecruiterDto> companyRecruiters(Long companyId) {
        Company c = find(companyId);
        access.requireCompanyAccess(c);
        return recruiters.findByCompanyId(companyId).stream().map(RecruiterDto::from).toList();
    }

    @Transactional
    public RecruiterDto assignRecruiter(Long recruiterId, Long companyId) {
        RecruiterProfile r = recruiters.findById(recruiterId).orElseThrow(() -> new ResourceNotFoundException("Recruiter not found"));
        Company c = companyId == null ? null : find(companyId);
        r.setCompany(c);
        recruiters.save(r);
        if (c != null) {
            notifications.send(r.getUser(), NotificationType.COMPANY, "Company assigned",
                    "You have been linked to " + c.getName() + ".", "/recruiter/company");
        }
        audit.log("RECRUITER_ASSIGNED", "RecruiterProfile", recruiterId, c == null ? "unassigned" : c.getName());
        return RecruiterDto.from(r);
    }

    @Transactional
    public RecruiterDto setRecruiterStatus(Long recruiterId, AccountStatus status) {
        RecruiterProfile r = recruiters.findById(recruiterId).orElseThrow(() -> new ResourceNotFoundException("Recruiter not found"));
        if (r.getUser().getId().equals(SecurityUtils.currentUserId())) throw new ForbiddenException("You cannot change your own account status");
        r.getUser().setStatus(status);
        recruiters.save(r);
        audit.log("RECRUITER_STATUS_" + status, "User", r.getUser().getId(), r.getUser().getEmail());
        return RecruiterDto.from(r);
    }

    // ------------------------------------------------------------------ helpers
    public Company find(Long id) {
        return companies.findById(id).orElseThrow(() -> new ResourceNotFoundException("Company not found"));
    }

    public CompanyDto toDto(Company c) {
        return CompanyDto.from(c, recruiters.countByCompanyId(c.getId()), jobs.countByCompanyId(c.getId()));
    }

    private void apply(Company c, CompanyRequest req) {
        c.setName(req.name().trim());
        c.setDescription(blank(req.description()));
        c.setIndustry(blank(req.industry()));
        c.setWebsite(blank(req.website()));
        c.setLocation(blank(req.location()));
        c.setCompanyEmail(blank(req.companyEmail()));
        c.setContactPerson(blank(req.contactPerson()));
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
