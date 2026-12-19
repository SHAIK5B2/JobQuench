package com.jobquench.service;

import com.jobquench.dto.PageResponse;
import com.jobquench.dto.SurveyDtos.*;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.QuestionType;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.entity.enums.SurveyStatus;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SurveyService {
    private final SurveyRepository surveys;
    private final SurveyResponseRepository responses;
    private final FeedbackRepository feedback;
    private final AccessService access;
    private final NotificationService notifications;
    private final AuditService audit;

    // ------------------------------------------------------------------ surveys
    @Transactional(readOnly = true)
    public PageResponse<SurveyDto> list(SurveyStatus status, Pageable pageable) {
        boolean staff = access.isStaff();
        User me = access.currentUser();
        Specification<Survey> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (staff) {
                if (status != null) ps.add(cb.equal(root.get("status"), status));
            } else {
                ps.add(cb.equal(root.get("status"), SurveyStatus.PUBLISHED));
                Set<RoleName> roles = new HashSet<>();
                me.getRoles().forEach(r -> roles.add(r.getName()));
                ps.add(cb.or(cb.isNull(root.get("targetRole")), root.get("targetRole").in(roles)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(surveys.findAll(spec, pageable), s -> toDto(s, me.getId(), false));
    }

    @Transactional(readOnly = true)
    public SurveyDto get(Long id) {
        Survey s = find(id);
        User me = access.currentUser();
        if (!access.isStaff()) requireVisible(s, me);
        return toDto(s, me.getId(), true);
    }

    @Transactional
    public SurveyDto create(SurveyRequest req) {
        Survey s = new Survey();
        s.setCreatedBy(access.currentUser());
        apply(s, req);
        s = surveys.save(s);
        audit.log("SURVEY_CREATED", "Survey", s.getId(), s.getTitle());
        return toDto(s, access.currentUser().getId(), true);
    }

    @Transactional
    public SurveyDto update(Long id, SurveyRequest req) {
        Survey s = find(id);
        if (s.getStatus() != SurveyStatus.DRAFT) throw new ConflictException("Only draft surveys can be edited");
        s.getQuestions().clear();
        surveys.saveAndFlush(s);
        apply(s, req);
        surveys.save(s);
        return toDto(s, access.currentUser().getId(), true);
    }

    @Transactional
    public SurveyDto publish(Long id) {
        Survey s = find(id);
        if (s.getStatus() != SurveyStatus.DRAFT) throw new ConflictException("Only draft surveys can be published");
        if (s.getDeadline() != null && s.getDeadline().isBefore(LocalDateTime.now())) throw new BadRequestException("The deadline is already in the past");
        s.setStatus(SurveyStatus.PUBLISHED);
        surveys.save(s);
        String msg = "A new survey is available: " + s.getTitle();
        if (s.getTargetRole() == null) {
            for (RoleName r : RoleName.values()) {
                if (r != RoleName.ADMIN) notifications.sendToRole(r, NotificationType.SURVEY, "New survey", msg, "/surveys");
            }
        } else {
            notifications.sendToRole(s.getTargetRole(), NotificationType.SURVEY, "New survey", msg, "/surveys");
        }
        audit.log("SURVEY_PUBLISHED", "Survey", id, s.getTitle());
        return toDto(s, access.currentUser().getId(), true);
    }

    @Transactional
    public SurveyDto close(Long id) {
        Survey s = find(id);
        if (s.getStatus() != SurveyStatus.PUBLISHED) throw new ConflictException("Only published surveys can be closed");
        s.setStatus(SurveyStatus.CLOSED);
        surveys.save(s);
        audit.log("SURVEY_CLOSED", "Survey", id, s.getTitle());
        return toDto(s, access.currentUser().getId(), true);
    }

    @Transactional
    public void delete(Long id) {
        Survey s = find(id);
        if (responses.countBySurveyId(id) > 0) throw new ConflictException("Surveys that already have responses cannot be deleted; close it instead");
        surveys.delete(s);
        audit.log("SURVEY_DELETED", "Survey", id, s.getTitle());
    }

    @Transactional
    public int closeExpired() {
        List<Survey> due = surveys.findByStatusAndDeadlineBefore(SurveyStatus.PUBLISHED, LocalDateTime.now());
        due.forEach(s -> s.setStatus(SurveyStatus.CLOSED));
        surveys.saveAll(due);
        return due.size();
    }

    @Transactional
    public void submit(Long id, SubmitRequest req) {
        Survey s = find(id);
        User me = access.currentUser();
        requireVisible(s, me);
        if (s.getStatus() != SurveyStatus.PUBLISHED) throw new ConflictException("This survey is not accepting responses");
        if (s.getDeadline() != null && s.getDeadline().isBefore(LocalDateTime.now())) throw new ConflictException("The survey deadline has passed");
        if (responses.existsBySurveyIdAndRespondentId(id, me.getId())) throw new ConflictException("You have already responded to this survey");

        Map<Long, AnswerInput> byQ = new HashMap<>();
        for (AnswerInput a : req.answers()) {
            if (byQ.put(a.questionId(), a) != null) throw new BadRequestException("Duplicate answer for question " + a.questionId());
        }
        Set<Long> valid = new HashSet<>();
        s.getQuestions().forEach(q -> valid.add(q.getId()));
        for (Long qid : byQ.keySet()) if (!valid.contains(qid)) throw new BadRequestException("Answer refers to a question outside this survey");

        SurveyResponse resp = new SurveyResponse();
        resp.setSurvey(s);
        resp.setRespondent(me);
        for (SurveyQuestion q : s.getQuestions()) {
            AnswerInput a = byQ.get(q.getId());
            boolean empty = a == null || (a.optionId() == null && a.rating() == null && (a.text() == null || a.text().isBlank()));
            if (empty) {
                if (q.isRequired()) throw new BadRequestException("Question is required: " + q.getQuestionText());
                continue;
            }
            SurveyAnswer ans = new SurveyAnswer();
            ans.setResponse(resp);
            ans.setQuestion(q);
            switch (q.getType()) {
                case MULTIPLE_CHOICE -> {
                    if (a.optionId() == null) throw new BadRequestException("Choose an option for: " + q.getQuestionText());
                    SurveyOption opt = q.getOptions().stream().filter(o -> o.getId().equals(a.optionId())).findFirst()
                            .orElseThrow(() -> new BadRequestException("Invalid option for: " + q.getQuestionText()));
                    ans.setSelectedOption(opt);
                }
                case RATING -> {
                    if (a.rating() == null) throw new BadRequestException("Give a rating (1-5) for: " + q.getQuestionText());
                    ans.setRatingValue(a.rating());
                }
                case YES_NO -> {
                    String t = a.text() == null ? "" : a.text().trim().toUpperCase();
                    if (!t.equals("YES") && !t.equals("NO")) throw new BadRequestException("Answer YES or NO for: " + q.getQuestionText());
                    ans.setAnswerText(t);
                }
                case TEXT -> {
                    if (a.text() == null || a.text().isBlank()) throw new BadRequestException("Write an answer for: " + q.getQuestionText());
                    ans.setAnswerText(a.text().trim());
                }
            }
            resp.getAnswers().add(ans);
        }
        responses.save(resp);
    }

    @Transactional(readOnly = true)
    public SurveyResults results(Long id) {
        Survey s = find(id);
        List<SurveyResponse> all = responses.findBySurveyId(id);
        List<QuestionResult> out = new ArrayList<>();
        for (SurveyQuestion q : s.getQuestions()) {
            Map<String, Long> counts = new LinkedHashMap<>();
            if (q.getType() == QuestionType.MULTIPLE_CHOICE) q.getOptions().forEach(o -> counts.put(o.getOptionText(), 0L));
            if (q.getType() == QuestionType.YES_NO) { counts.put("YES", 0L); counts.put("NO", 0L); }
            if (q.getType() == QuestionType.RATING) for (int i = 1; i <= 5; i++) counts.put(String.valueOf(i), 0L);
            long answered = 0;
            double sum = 0;
            long ratings = 0;
            List<String> texts = new ArrayList<>();
            for (SurveyResponse r : all) {
                for (SurveyAnswer a : r.getAnswers()) {
                    if (!a.getQuestion().getId().equals(q.getId())) continue;
                    answered++;
                    switch (q.getType()) {
                        case MULTIPLE_CHOICE -> counts.merge(a.getSelectedOption().getOptionText(), 1L, Long::sum);
                        case YES_NO -> counts.merge(a.getAnswerText(), 1L, Long::sum);
                        case RATING -> { counts.merge(String.valueOf(a.getRatingValue()), 1L, Long::sum); sum += a.getRatingValue(); ratings++; }
                        case TEXT -> texts.add(a.getAnswerText());
                    }
                }
            }
            Double avg = ratings == 0 ? null : Math.round(sum / ratings * 100.0) / 100.0;
            out.add(new QuestionResult(q.getId(), q.getQuestionText(), q.getType(), answered, counts, avg, texts));
        }
        return new SurveyResults(id, s.getTitle(), s.getStatus(), all.size(), out);
    }

    // ------------------------------------------------------------------ feedback
    @Transactional
    public FeedbackDto submitFeedback(FeedbackRequest req) {
        Feedback f = new Feedback();
        f.setUser(access.currentUser());
        f.setCategory(req.category().trim());
        f.setSubject(req.subject().trim());
        f.setMessage(req.message().trim());
        f.setRating(req.rating());
        return FeedbackDto.from(feedback.save(f));
    }

    @Transactional(readOnly = true)
    public List<FeedbackDto> myFeedback() {
        return feedback.findByUserIdOrderByCreatedAtDesc(SecurityUtils.currentUserId()).stream().map(FeedbackDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedbackDto> allFeedback(String category, Pageable pageable) {
        Specification<Feedback> spec = (root, q, cb) -> category == null || category.isBlank() ? cb.conjunction()
                : cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase());
        return PageResponse.of(feedback.findAll(spec, pageable), FeedbackDto::from);
    }

    // ------------------------------------------------------------------ helpers
    private Survey find(Long id) { return surveys.findById(id).orElseThrow(() -> new ResourceNotFoundException("Survey not found")); }

    private void requireVisible(Survey s, User me) {
        boolean roleOk = s.getTargetRole() == null || me.hasRole(s.getTargetRole());
        if (s.getStatus() == SurveyStatus.DRAFT || !roleOk) throw new ForbiddenException("This survey is not available to you");
    }

    private void apply(Survey s, SurveyRequest req) {
        if (req.deadline() != null && req.deadline().isBefore(LocalDateTime.now())) throw new BadRequestException("The deadline must be in the future");
        s.setTitle(req.title().trim());
        s.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        s.setTargetRole(req.targetRole());
        s.setDeadline(req.deadline());
        int qi = 0;
        for (QuestionInput in : req.questions()) {
            SurveyQuestion q = new SurveyQuestion();
            q.setSurvey(s);
            q.setQuestionText(in.text().trim());
            q.setType(in.type());
            q.setRequired(in.required() == null || in.required());
            q.setOrderIndex(qi++);
            if (in.type() == QuestionType.MULTIPLE_CHOICE) {
                List<String> opts = in.options() == null ? List.of() : in.options();
                if (opts.size() < 2) throw new BadRequestException("Multiple-choice questions need at least two options: " + in.text());
                int oi = 0;
                for (String o : opts) {
                    SurveyOption so = new SurveyOption();
                    so.setQuestion(q);
                    so.setOptionText(o.trim());
                    so.setOrderIndex(oi++);
                    q.getOptions().add(so);
                }
            }
            s.getQuestions().add(q);
        }
    }

    private SurveyDto toDto(Survey s, Long userId, boolean withQuestions) {
        List<QuestionDto> qs = withQuestions ? s.getQuestions().stream().map(q -> new QuestionDto(q.getId(), q.getQuestionText(), q.getType(), q.isRequired(),
                q.getOptions().stream().map(o -> new OptionDto(o.getId(), o.getOptionText())).toList())).toList() : List.of();
        return new SurveyDto(s.getId(), s.getTitle(), s.getDescription(), s.getTargetRole(), s.getDeadline(), s.getStatus(),
                s.getCreatedBy() == null ? null : s.getCreatedBy().getFullName(), s.getQuestions().size(), responses.countBySurveyId(s.getId()),
                responses.existsBySurveyIdAndRespondentId(s.getId(), userId), qs, s.getCreatedAt());
    }
}
