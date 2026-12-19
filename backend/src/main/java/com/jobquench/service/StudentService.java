package com.jobquench.service;

import com.jobquench.dto.FileDownload;
import com.jobquench.dto.PageResponse;
import com.jobquench.dto.StudentDtos.*;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.PlacementStatus;
import com.jobquench.entity.enums.SkillCategory;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import com.jobquench.util.ProfileCompletion;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
@RequiredArgsConstructor
public class StudentService {
    private static final List<PlacementStatus> PLACED = List.of(PlacementStatus.ACCEPTED, PlacementStatus.JOINED);

    private final StudentProfileRepository students;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final AcademicYearRepository academicYears;
    private final SkillRepository skills;
    private final ResumeRepository resumes;
    private final DocumentRepository documents;
    private final PlacementRecordRepository placements;
    private final AccessService access;
    private final FileStorageService storage;
    private final AuditService audit;

    // ------------------------------------------------------------------ reads
    @Transactional(readOnly = true)
    public StudentProfileDto getMine() { return toDto(access.currentStudent()); }

    @Transactional(readOnly = true)
    public StudentProfileDto get(Long id) {
        StudentProfile p = find(id);
        access.requireCanViewStudent(p);
        return toDto(p);
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentSummaryDto> search(String q, Long departmentId, Integer graduationYear, Long academicYearId,
                                                  Boolean placed, Pageable pageable) {
        Set<Long> placedIds = new HashSet<>(placements.findStudentIdsByStatusIn(PLACED));
        Specification<StudentProfile> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<StudentProfile, User> user = root.join("user");
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(user.get("fullName")), like), cb.like(cb.lower(user.get("email")), like),
                        cb.like(cb.lower(root.get("registrationNumber")), like)));
            }
            if (departmentId != null) ps.add(cb.equal(root.get("department").get("id"), departmentId));
            if (graduationYear != null) ps.add(cb.equal(root.get("graduationYear"), graduationYear));
            if (academicYearId != null) ps.add(cb.equal(root.get("academicYear").get("id"), academicYearId));
            if (placed != null) {
                if (placed) ps.add(placedIds.isEmpty() ? cb.disjunction() : root.get("id").in(placedIds));
                else if (!placedIds.isEmpty()) ps.add(cb.not(root.get("id").in(placedIds)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(students.findAll(spec, pageable), p -> toSummary(p, placedIds.contains(p.getId())));
    }

    // ------------------------------------------------------------------ writes
    @Transactional
    public StudentProfileDto update(Long id, StudentProfileRequest req) {
        StudentProfile p = find(id);
        access.requireCanEditStudent(p);

        String reg = req.registrationNumber().trim();
        if (!reg.equalsIgnoreCase(p.getRegistrationNumber()) && students.existsByRegistrationNumberIgnoreCase(reg)) {
            throw new ConflictException("This registration number is already used by another student");
        }
        User user = p.getUser();
        user.setFullName(req.fullName().trim());
        user.setPhone(blankToNull(req.phone()));
        users.save(user);

        p.setRegistrationNumber(reg);
        p.setDepartment(departments.findById(req.departmentId()).orElseThrow(() -> new BadRequestException("Unknown department")));
        p.setAcademicYear(req.academicYearId() == null ? null
                : academicYears.findById(req.academicYearId()).orElseThrow(() -> new BadRequestException("Unknown academic year")));
        p.setDegree(req.degree().trim());
        p.setGraduationYear(req.graduationYear());
        p.setCgpa(req.cgpa());
        p.setBacklogCount(req.backlogCount());
        p.setLinkedinUrl(blankToNull(req.linkedinUrl()));
        p.setGithubUrl(blankToNull(req.githubUrl()));
        p.setPortfolioUrl(blankToNull(req.portfolioUrl()));
        p.setPreferredLocation(blankToNull(req.preferredLocation()));
        p.setPreferredEmploymentType(req.preferredEmploymentType());

        if (req.skills() != null) applySkills(p, req.skills());
        if (req.projects() != null) {
            p.getProjects().clear();
            for (ProjectInput in : req.projects()) {
                StudentProject sp = new StudentProject();
                sp.setStudent(p);
                sp.setTitle(in.title().trim());
                sp.setDescription(blankToNull(in.description()));
                sp.setTechStack(blankToNull(in.techStack()));
                sp.setProjectUrl(blankToNull(in.projectUrl()));
                p.getProjects().add(sp);
            }
        }
        if (req.certifications() != null) {
            p.getCertifications().clear();
            for (CertificationInput in : req.certifications()) {
                StudentCertification sc = new StudentCertification();
                sc.setStudent(p);
                sc.setName(in.name().trim());
                sc.setIssuer(blankToNull(in.issuer()));
                sc.setIssueDate(in.issueDate());
                sc.setCredentialUrl(blankToNull(in.credentialUrl()));
                if (in.documentId() != null) {
                    Document d = documents.findById(in.documentId()).orElseThrow(() -> new BadRequestException("Unknown document"));
                    if (!d.getOwner().getId().equals(user.getId())) throw new BadRequestException("Document does not belong to this student");
                    sc.setDocument(d);
                }
                p.getCertifications().add(sc);
            }
        }
        if (req.experiences() != null) {
            p.getExperiences().clear();
            for (ExperienceInput in : req.experiences()) {
                if (in.startDate() != null && in.endDate() != null && in.endDate().isBefore(in.startDate())) {
                    throw new BadRequestException("Experience end date cannot be before start date");
                }
                StudentExperience se = new StudentExperience();
                se.setStudent(p);
                se.setType(in.type());
                se.setOrganization(in.organization().trim());
                se.setJobRole(in.jobRole().trim());
                se.setStartDate(in.startDate());
                se.setEndDate(in.endDate());
                se.setDescription(blankToNull(in.description()));
                p.getExperiences().add(se);
            }
        }
        p.setProfileCompletion(ProfileCompletion.compute(p, resumes.existsByStudentIdAndActiveTrue(p.getId())));
        students.save(p);
        audit.log("STUDENT_PROFILE_UPDATED", "StudentProfile", p.getId(), "Completion " + p.getProfileCompletion() + "%");
        return toDto(p);
    }

    @Transactional
    public StudentProfileDto setEligibility(Long id, EligibilityUpdateRequest req) {
        StudentProfile p = find(id);
        p.setPlacementEligible(req.eligible());
        p.setEligibilityRemarks(blankToNull(req.remarks()));
        students.save(p);
        audit.log("STUDENT_ELIGIBILITY_CHANGED", "StudentProfile", p.getId(), "eligible=" + req.eligible());
        return toDto(p);
    }

    // ------------------------------------------------------------------ resumes
    @Transactional
    public ResumeDto uploadResume(Long studentId, MultipartFile file) {
        StudentProfile p = find(studentId);
        access.requireCanEditStudent(p);
        String stored = storage.store(file, "resumes/" + p.getId(), FileStorageService.PDF_ONLY);
        resumes.findByStudentIdAndActiveTrue(p.getId()).forEach(old -> {
            old.setActive(false);
            resumes.save(old);
        });
        Resume r = new Resume();
        r.setStudent(p);
        r.setOriginalName(FileStorageService.sanitizeName(file.getOriginalFilename()));
        r.setStoredName(stored);
        r.setContentType("application/pdf");
        r.setSizeBytes(file.getSize());
        r.setActive(true);
        r = resumes.save(r);
        p.setProfileCompletion(ProfileCompletion.compute(p, true));
        students.save(p);
        audit.log("RESUME_UPLOADED", "Resume", r.getId(), r.getOriginalName());
        return ResumeDto.from(r, true);
    }

    @Transactional(readOnly = true)
    public List<ResumeDto> resumeHistory(Long studentId) {
        StudentProfile p = find(studentId);
        access.requireCanViewStudent(p);
        return resumes.findByStudentIdOrderByCreatedAtDesc(p.getId()).stream()
                .map(x -> ResumeDto.from(x, storage.exists(x.getStoredName()))).toList();
    }

    @Transactional(readOnly = true)
    public FileDownload downloadResume(Long studentId, Long resumeId) {
        StudentProfile p = find(studentId);
        access.requireCanViewStudent(p);
        Resume r = resumeId == null
                ? resumes.findFirstByStudentIdAndActiveTrueOrderByCreatedAtDesc(p.getId()).orElseThrow(() -> new ResourceNotFoundException("No resume uploaded"))
                : resumes.findById(resumeId).filter(x -> x.getStudent().getId().equals(p.getId())).orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        try {
            return new FileDownload(storage.load(r.getStoredName()), r.getOriginalName(), "application/pdf");
        } catch (ResourceNotFoundException e) {
            boolean own = p.getUser() != null && Objects.equals(p.getUser().getId(), SecurityUtils.currentUserId());
            throw new ResourceNotFoundException(own
                    ? "Your resume file is missing on the server. Please upload it again from Resumes & Documents."
                    : "This student's resume file is missing on the server. Please ask the student to upload it again.");
        }
    }

    // ------------------------------------------------------------------ helpers
    public StudentProfile find(Long id) {
        return students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    public boolean isPlaced(Long studentId) { return placements.existsByStudentIdAndStatusIn(studentId, PLACED); }

    public StudentProfileDto toDto(StudentProfile p) {
        User u = p.getUser();
        Resume resume = resumes.findFirstByStudentIdAndActiveTrueOrderByCreatedAtDesc(p.getId()).orElse(null);
        Department d = p.getDepartment();
        AcademicYear ay = p.getAcademicYear();
        return new StudentProfileDto(p.getId(), u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), p.getRegistrationNumber(),
                d == null ? null : d.getId(), d == null ? null : d.getName(), p.getDegree(),
                ay == null ? null : ay.getId(), ay == null ? null : ay.getLabel(), p.getGraduationYear(), p.getCgpa(),
                p.getBacklogCount(), p.getLinkedinUrl(), p.getGithubUrl(), p.getPortfolioUrl(), p.getPreferredLocation(),
                p.getPreferredEmploymentType(), p.getProfileCompletion(), p.isPlacementEligible(), p.getEligibilityRemarks(),
                isPlaced(p.getId()), u.getStatus(), resume == null ? null : ResumeDto.from(resume, storage.exists(resume.getStoredName())),
                p.getSkills().stream().map(StudentSkillDto::from).sorted(Comparator.comparing(StudentSkillDto::name, String.CASE_INSENSITIVE_ORDER)).toList(),
                p.getProjects().stream().map(ProjectDto::from).toList(),
                p.getCertifications().stream().map(CertificationDto::from).toList(),
                p.getExperiences().stream().map(ExperienceDto::from).toList());
    }

    public StudentSummaryDto toSummary(StudentProfile p, boolean placed) {
        User u = p.getUser();
        Department d = p.getDepartment();
        return new StudentSummaryDto(p.getId(), u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), p.getRegistrationNumber(),
                d == null ? null : d.getId(), d == null ? null : d.getName(), p.getGraduationYear(), p.getCgpa(), p.getBacklogCount(),
                p.getProfileCompletion(), p.isPlacementEligible(), placed, u.getStatus());
    }

    private void applySkills(StudentProfile p, List<SkillInput> inputs) {
        Map<String, StudentSkill> existing = new HashMap<>();
        for (StudentSkill ss : p.getSkills()) existing.put(ss.getSkill().getName().toLowerCase(), ss);
        Set<String> keep = new HashSet<>();
        for (SkillInput in : inputs) {
            final String name = in.name().trim();
            if (name.isEmpty()) continue;
            String key = name.toLowerCase();
            if (!keep.add(key)) continue;
            StudentSkill ss = existing.get(key);
            if (ss == null) {
                final SkillCategory category = in.category() == null ? SkillCategory.TECHNICAL : in.category();
                Skill skill = skills.findByNameIgnoreCase(name).orElseGet(() -> skills.save(new Skill(name, category)));
                ss = new StudentSkill();
                ss.setStudent(p);
                ss.setSkill(skill);
                p.getSkills().add(ss);
            }
            ss.setProficiency(in.proficiency() == null ? 3 : in.proficiency());
        }
        p.getSkills().removeIf(ss -> !keep.contains(ss.getSkill().getName().toLowerCase()));
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
