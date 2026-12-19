package com.jobquench.service;

import com.jobquench.dto.PageResponse;
import com.jobquench.dto.ReviewDtos.*;
import com.jobquench.entity.Company;
import com.jobquench.entity.CompanyReview;
import com.jobquench.entity.InterviewExperience;
import com.jobquench.entity.User;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.CompanyRepository;
import com.jobquench.repository.CompanyReviewRepository;
import com.jobquench.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final CompanyReviewRepository reviews;
    private final CompanyRepository companies;
    private final AccessService access;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public PageResponse<ReviewDto> list(Long companyId, String jobRole, Boolean interviewOnly, boolean moderationView, Pageable pageable) {
        boolean staff = access.isStaff();
        Long me = SecurityUtils.currentUserId();
        Specification<CompanyReview> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (!(staff && moderationView)) ps.add(cb.isFalse(root.get("hidden")));
            if (staff && moderationView) ps.add(cb.or(cb.isTrue(root.get("flagged")), cb.isTrue(root.get("hidden"))));
            if (companyId != null) ps.add(cb.equal(root.get("company").get("id"), companyId));
            if (jobRole != null && !jobRole.isBlank()) ps.add(cb.like(cb.lower(root.get("jobRole")), "%" + jobRole.trim().toLowerCase() + "%"));
            if (Boolean.TRUE.equals(interviewOnly)) ps.add(cb.isNotNull(root.get("interviewExperience")));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(reviews.findAll(spec, pageable), r -> ReviewDto.from(r, r.getAuthor().getId().equals(me)));
    }

    @Transactional(readOnly = true)
    public RatingSummary summary(Long companyId) {
        Company c = companies.findById(companyId).orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        Double avg = reviews.averageRating(companyId);
        return new RatingSummary(companyId, c.getName(), avg == null ? null : Math.round(avg * 10.0) / 10.0, reviews.countByCompanyIdAndHiddenFalse(companyId));
    }

    @Transactional
    public ReviewDto create(ReviewRequest req) {
        User author = access.currentUser();
        Company c = companies.findById(req.companyId()).orElseThrow(() -> new BadRequestException("Unknown company"));
        CompanyReview r = new CompanyReview();
        r.setCompany(c);
        r.setAuthor(author);
        apply(r, req);
        r = reviews.save(r);
        audit.log("REVIEW_CREATED", "CompanyReview", r.getId(), c.getName());
        return ReviewDto.from(r, true);
    }

    @Transactional
    public ReviewDto update(Long id, ReviewRequest req) {
        CompanyReview r = find(id);
        if (!r.getAuthor().getId().equals(SecurityUtils.currentUserId())) throw new ForbiddenException("You can only edit your own reviews");
        if (!r.getCompany().getId().equals(req.companyId())) throw new BadRequestException("The company of a review cannot be changed");
        apply(r, req);
        reviews.save(r);
        return ReviewDto.from(r, true);
    }

    @Transactional
    public void delete(Long id) {
        CompanyReview r = find(id);
        boolean own = r.getAuthor().getId().equals(SecurityUtils.currentUserId());
        if (!own && !access.isStaff()) throw new ForbiddenException("You can only delete your own reviews");
        reviews.delete(r);
        audit.log("REVIEW_DELETED", "CompanyReview", id, own ? "by author" : "by staff");
    }

    @Transactional
    public ReviewDto flag(Long id) {
        CompanyReview r = find(id);
        if (r.getAuthor().getId().equals(SecurityUtils.currentUserId())) throw new BadRequestException("You cannot report your own review");
        r.setFlagged(true);
        reviews.save(r);
        return ReviewDto.from(r, false);
    }

    @Transactional
    public ReviewDto moderate(Long id, ModerateRequest req) {
        CompanyReview r = find(id);
        r.setHidden(req.hidden());
        r.setFlagged(false);
        r.setModerationNote(req.note() == null || req.note().isBlank() ? null : req.note().trim());
        reviews.save(r);
        audit.log(req.hidden() ? "REVIEW_HIDDEN" : "REVIEW_RESTORED", "CompanyReview", id, r.getModerationNote());
        return ReviewDto.from(r, false);
    }

    private CompanyReview find(Long id) { return reviews.findById(id).orElseThrow(() -> new ResourceNotFoundException("Review not found")); }

    private void apply(CompanyReview r, ReviewRequest req) {
        r.setJobRole(req.jobRole() == null || req.jobRole().isBlank() ? null : req.jobRole().trim());
        r.setRating(req.rating());
        r.setReviewText(req.reviewText() == null || req.reviewText().isBlank() ? null : req.reviewText().trim());
        if (req.interview() == null) {
            r.setInterviewExperience(null);
        } else {
            InterviewExperience e = r.getInterviewExperience() == null ? new InterviewExperience() : r.getInterviewExperience();
            e.setReview(r);
            e.setDifficulty(req.interview().difficulty());
            e.setTechnicalQuestions(blank(req.interview().technicalQuestions()));
            e.setHrExperience(blank(req.interview().hrExperience()));
            e.setExperienceText(blank(req.interview().experienceText()));
            r.setInterviewExperience(e);
        }
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
