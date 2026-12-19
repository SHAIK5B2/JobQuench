package com.jobquench.service;

import com.jobquench.dto.AlumniDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.MentorshipStatus;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.SkillCategory;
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

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlumniService {
    private final AlumniProfileRepository alumni;
    private final AlumniOpportunityRepository opportunities;
    private final MentorshipRequestRepository mentorships;
    private final DepartmentRepository departments;
    private final SkillRepository skills;
    private final UserRepository users;
    private final AccessService access;
    private final ChatService chat;
    private final NotificationService notifications;
    private final AuditService audit;

    // ------------------------------------------------------------------ directory
    @Transactional(readOnly = true)
    public PageResponse<AlumniDto> search(String q, String company, String industry, String jobRole, Long departmentId,
                                          Integer graduationYear, Pageable pageable) {
        Specification<AlumniProfile> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<AlumniProfile, User> user = root.join("user");
            ps.add(cb.equal(user.get("status"), AccountStatus.ACTIVE));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(user.get("fullName")), like), cb.like(cb.lower(root.get("currentCompany")), like),
                        cb.like(cb.lower(root.get("currentJobRole")), like), cb.like(cb.lower(root.get("industry")), like)));
            }
            if (company != null && !company.isBlank()) ps.add(cb.equal(cb.lower(root.get("currentCompany")), company.trim().toLowerCase()));
            if (industry != null && !industry.isBlank()) ps.add(cb.equal(cb.lower(root.get("industry")), industry.trim().toLowerCase()));
            if (jobRole != null && !jobRole.isBlank()) ps.add(cb.like(cb.lower(root.get("currentJobRole")), "%" + jobRole.trim().toLowerCase() + "%"));
            if (departmentId != null) ps.add(cb.equal(root.get("department").get("id"), departmentId));
            if (graduationYear != null) ps.add(cb.equal(root.get("graduationYear"), graduationYear));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(alumni.findAll(spec, pageable), AlumniDto::from);
    }

    @Transactional(readOnly = true)
    public AlumniFilters filters() {
        List<AlumniProfile> all = alumni.findAll();
        return new AlumniFilters(distinct(all.stream().map(AlumniProfile::getCurrentCompany)), distinct(all.stream().map(AlumniProfile::getIndustry)),
                distinct(all.stream().map(AlumniProfile::getCurrentJobRole)));
    }

    @Transactional(readOnly = true)
    public AlumniDto get(Long id) { return AlumniDto.from(find(id)); }

    @Transactional(readOnly = true)
    public AlumniDto mine() { return AlumniDto.from(access.currentAlumni()); }

    @Transactional
    public AlumniDto updateMine(AlumniRequest req) { return update(access.currentAlumni(), req); }

    /** Placement officers / admins manage alumni information. */
    @Transactional
    public AlumniDto updateById(Long id, AlumniRequest req) { return update(find(id), req); }

    private AlumniDto update(AlumniProfile a, AlumniRequest req) {
        User u = a.getUser();
        u.setFullName(req.fullName().trim());
        users.save(u);
        a.setGraduationYear(req.graduationYear());
        a.setDepartment(req.departmentId() == null ? null : departments.findById(req.departmentId()).orElseThrow(() -> new BadRequestException("Unknown department")));
        a.setCurrentCompany(blank(req.currentCompany()));
        a.setCurrentJobRole(blank(req.currentJobRole()));
        a.setIndustry(blank(req.industry()));
        a.setExperienceYears(req.experienceYears());
        a.setCareerJourney(blank(req.careerJourney()));
        a.setInterviewTips(blank(req.interviewTips()));
        a.setLinkedinUrl(blank(req.linkedinUrl()));
        if (req.openToMentorship() != null) a.setOpenToMentorship(req.openToMentorship());
        if (req.skills() != null) {
            Set<Skill> set = new HashSet<>();
            for (String raw : req.skills()) {
                final String name = raw.trim();
                if (!name.isEmpty()) set.add(skills.findByNameIgnoreCase(name).orElseGet(() -> skills.save(new Skill(name, SkillCategory.TECHNICAL))));
            }
            a.getSkills().clear();
            a.getSkills().addAll(set);
        }
        alumni.save(a);
        audit.log("ALUMNI_PROFILE_UPDATED", "AlumniProfile", a.getId(), u.getEmail());
        return AlumniDto.from(a);
    }

    // ------------------------------------------------------------------ opportunities
    @Transactional(readOnly = true)
    public List<OpportunityDto> opportunities() {
        return opportunities.findAllByOrderByCreatedAtDesc().stream().map(OpportunityDto::from).toList();
    }

    @Transactional
    public OpportunityDto addOpportunity(OpportunityRequest req) {
        AlumniProfile a = access.currentAlumni();
        AlumniOpportunity o = new AlumniOpportunity();
        o.setAlumni(a);
        o.setTitle(req.title().trim());
        o.setCompany(blank(req.company()) != null ? blank(req.company()) : a.getCurrentCompany());
        o.setLocation(blank(req.location()));
        o.setDescription(blank(req.description()));
        o.setApplyUrl(blank(req.applyUrl()));
        return OpportunityDto.from(opportunities.save(o));
    }

    @Transactional
    public void deleteOpportunity(Long id) {
        AlumniOpportunity o = opportunities.findById(id).orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        if (!o.getAlumni().getUser().getId().equals(SecurityUtils.currentUserId()) && !access.isStaff()) {
            throw new ForbiddenException("You can only delete your own posts");
        }
        opportunities.delete(o);
    }

    // ------------------------------------------------------------------ mentorship
    @Transactional
    public MentorshipDto requestMentorship(MentorshipCreateRequest req) {
        User student = access.currentUser();
        AlumniProfile a = find(req.alumniId());
        if (!a.isOpenToMentorship()) throw new ConflictException("This alumnus is not accepting mentorship requests right now");
        if (mentorships.existsByStudentIdAndAlumniIdAndStatus(student.getId(), a.getId(), MentorshipStatus.PENDING)) {
            throw new ConflictException("You already have a pending request to this alumnus");
        }
        MentorshipRequest m = new MentorshipRequest();
        m.setStudent(student);
        m.setAlumni(a);
        m.setMessage(req.message().trim());
        m = mentorships.save(m);
        notifications.send(a.getUser(), NotificationType.MENTORSHIP_REQUEST, "New mentorship request",
                student.getFullName() + " would like you to mentor them.", "/alumni/mentorship");
        audit.log("MENTORSHIP_REQUESTED", "MentorshipRequest", m.getId(), a.getUser().getEmail());
        return MentorshipDto.from(m);
    }

    @Transactional(readOnly = true)
    public List<MentorshipDto> myMentorships() {
        Long uid = SecurityUtils.currentUserId();
        List<MentorshipRequest> list = SecurityUtils.hasRole(com.jobquench.entity.enums.RoleName.ALUMNI)
                ? mentorships.findByAlumniUserIdOrderByCreatedAtDesc(uid) : mentorships.findByStudentIdOrderByCreatedAtDesc(uid);
        return list.stream().map(MentorshipDto::from).toList();
    }

    @Transactional
    public MentorshipDto respond(Long id, MentorshipRespondRequest req) {
        MentorshipRequest m = mentorships.findById(id).orElseThrow(() -> new ResourceNotFoundException("Request not found"));
        if (!m.getAlumni().getUser().getId().equals(SecurityUtils.currentUserId())) throw new ForbiddenException("This request is not addressed to you");
        if (m.getStatus() != MentorshipStatus.PENDING) throw new ConflictException("This request has already been answered");
        m.setStatus(req.accept() ? MentorshipStatus.ACCEPTED : MentorshipStatus.REJECTED);
        m.setResponseMessage(blank(req.message()));
        m.setRespondedAt(LocalDateTime.now());
        mentorships.save(m);
        if (req.accept()) chat.ensureConversation(m.getStudent(), m.getAlumni().getUser());
        notifications.send(m.getStudent(), NotificationType.MENTORSHIP_RESPONSE, "Mentorship request " + (req.accept() ? "accepted" : "declined"),
                m.getAlumni().getUser().getFullName() + (req.accept() ? " accepted your request. You can now chat." : " declined your request.")
                        + (m.getResponseMessage() == null ? "" : " \"" + m.getResponseMessage() + "\""), req.accept() ? "/chat" : "/student/mentorship");
        audit.log("MENTORSHIP_" + m.getStatus(), "MentorshipRequest", id, null);
        return MentorshipDto.from(m);
    }

    @Transactional
    public MentorshipDto cancel(Long id) {
        MentorshipRequest m = mentorships.findById(id).orElseThrow(() -> new ResourceNotFoundException("Request not found"));
        if (!m.getStudent().getId().equals(SecurityUtils.currentUserId())) throw new ForbiddenException("This is not your request");
        if (m.getStatus() != MentorshipStatus.PENDING) throw new ConflictException("Only pending requests can be cancelled");
        m.setStatus(MentorshipStatus.CANCELLED);
        mentorships.save(m);
        return MentorshipDto.from(m);
    }

    // ------------------------------------------------------------------ helpers
    private AlumniProfile find(Long id) { return alumni.findById(id).orElseThrow(() -> new ResourceNotFoundException("Alumni profile not found")); }

    private static List<String> distinct(java.util.stream.Stream<String> s) {
        return s.filter(x -> x != null && !x.isBlank()).map(String::trim).collect(Collectors.toCollection(() -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER))).stream().toList();
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
