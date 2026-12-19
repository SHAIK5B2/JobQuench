package com.jobquench.service;

import com.jobquench.dto.CourseDtos.*;
import com.jobquench.dto.EligibilityResult;
import com.jobquench.dto.JobDtos.JobDto;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.CourseCategory;
import com.jobquench.entity.enums.CourseLevel;
import com.jobquench.entity.enums.CourseProgressStatus;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.SkillCategory;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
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
public class CourseService {
    private final CourseRepository courses;
    private final CourseProgressRepository progress;
    private final SavedCourseRepository saved;
    private final SkillRepository skills;
    private final JobRepository jobs;
    private final AccessService access;
    private final EligibilityService eligibility;
    private final JobService jobService;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public PageResponse<CourseDto> list(String q, CourseCategory category, CourseLevel difficulty, String skill, boolean savedOnly,
                                        boolean inProgressOnly, boolean completedOnly, Pageable pageable) {
        StudentProfile sp = access.isStudent() ? access.currentStudent() : null;
        boolean staff = access.isStaff();
        Set<Long> savedIds = new HashSet<>();
        Map<Long, CourseProgress> prog = new HashMap<>();
        if (sp != null) {
            saved.findByStudentIdOrderByCreatedAtDesc(sp.getId()).forEach(s -> savedIds.add(s.getCourse().getId()));
            progress.findByStudentId(sp.getId()).forEach(p -> prog.put(p.getCourse().getId(), p));
        }
        Specification<Course> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (!staff) ps.add(cb.isTrue(root.get("active")));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("title")), like), cb.like(cb.lower(root.get("description")), like),
                        cb.like(cb.lower(root.get("instructor")), like)));
            }
            if (category != null) ps.add(cb.equal(root.get("category"), category));
            if (difficulty != null) ps.add(cb.equal(root.get("difficulty"), difficulty));
            if (skill != null && !skill.isBlank()) ps.add(cb.equal(cb.lower(root.get("skill").get("name")), skill.trim().toLowerCase()));
            if (sp != null && savedOnly) ps.add(savedIds.isEmpty() ? cb.disjunction() : root.get("id").in(savedIds));
            if (sp != null && inProgressOnly) {
                Set<Long> ids = prog.values().stream().filter(p -> p.getStatus() == CourseProgressStatus.IN_PROGRESS).map(p -> p.getCourse().getId()).collect(Collectors.toSet());
                ps.add(ids.isEmpty() ? cb.disjunction() : root.get("id").in(ids));
            }
            if (sp != null && completedOnly) {
                Set<Long> ids = prog.values().stream().filter(p -> p.getStatus() == CourseProgressStatus.COMPLETED).map(p -> p.getCourse().getId()).collect(Collectors.toSet());
                ps.add(ids.isEmpty() ? cb.disjunction() : root.get("id").in(ids));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(courses.findAll(spec, pageable), c -> toDto(c, sp != null, savedIds, prog));
    }

    @Transactional(readOnly = true)
    public CourseDto get(Long id) {
        Course c = find(id);
        if (access.isStudent()) {
            StudentProfile sp = access.currentStudent();
            return CourseDto.from(c, saved.findByStudentIdAndCourseId(sp.getId(), id).isPresent(),
                    progress.findByStudentIdAndCourseId(sp.getId(), id).map(ProgressDto::from).orElse(null));
        }
        return CourseDto.from(c, null, null);
    }

    @Transactional
    public CourseDto create(CourseRequest req) {
        Course c = new Course();
        apply(c, req);
        c = courses.save(c);
        audit.log("COURSE_CREATED", "Course", c.getId(), c.getTitle());
        return CourseDto.from(c, null, null);
    }

    @Transactional
    public CourseDto update(Long id, CourseRequest req) {
        Course c = find(id);
        apply(c, req);
        courses.save(c);
        audit.log("COURSE_UPDATED", "Course", id, c.getTitle());
        return CourseDto.from(c, null, null);
    }

    @Transactional
    public void delete(Long id) {
        Course c = find(id);
        boolean referenced = progress.findAll().stream().anyMatch(p -> p.getCourse().getId().equals(id))
                || saved.findAll().stream().anyMatch(s -> s.getCourse().getId().equals(id));
        if (referenced) {
            c.setActive(false);
            courses.save(c);
            audit.log("COURSE_DEACTIVATED", "Course", id, c.getTitle());
        } else {
            courses.delete(c);
            audit.log("COURSE_DELETED", "Course", id, c.getTitle());
        }
    }

    // ------------------------------------------------------------------ student actions
    @Transactional
    public CourseDto save(Long courseId) {
        StudentProfile sp = access.currentStudent();
        Course c = find(courseId);
        if (saved.findByStudentIdAndCourseId(sp.getId(), courseId).isEmpty()) {
            SavedCourse s = new SavedCourse();
            s.setStudent(sp);
            s.setCourse(c);
            saved.save(s);
        }
        return get(courseId);
    }

    @Transactional
    public CourseDto unsave(Long courseId) {
        StudentProfile sp = access.currentStudent();
        saved.findByStudentIdAndCourseId(sp.getId(), courseId).ifPresent(saved::delete);
        return get(courseId);
    }

    @Transactional
    public ProgressDto start(Long courseId) {
        StudentProfile sp = access.currentStudent();
        Course c = find(courseId);
        if (!c.isActive()) throw new ConflictException("This course is no longer available");
        CourseProgress p = progress.findByStudentIdAndCourseId(sp.getId(), courseId).orElseGet(() -> {
            CourseProgress np = new CourseProgress();
            np.setStudent(sp);
            np.setCourse(c);
            np.setStartedAt(LocalDateTime.now());
            return progress.save(np);
        });
        return ProgressDto.from(p);
    }

    @Transactional
    public ProgressDto completeLesson(Long courseId) {
        StudentProfile sp = access.currentStudent();
        CourseProgress p = progress.findByStudentIdAndCourseId(sp.getId(), courseId)
                .orElseThrow(() -> new ConflictException("Start the course before marking lessons as completed"));
        if (p.getStatus() == CourseProgressStatus.COMPLETED) throw new ConflictException("You have already completed this course");
        p.setCompletedLessons(p.getCompletedLessons() + 1);
        if (p.getCompletedLessons() >= p.getCourse().getTotalLessons()) {
            p.setCompletedLessons(p.getCourse().getTotalLessons());
            p.setStatus(CourseProgressStatus.COMPLETED);
            p.setCompletedAt(LocalDateTime.now());
        }
        progress.save(p);
        return ProgressDto.from(p);
    }

    @Transactional(readOnly = true)
    public List<ProgressDto> myProgress() {
        return progress.findByStudentId(access.currentStudent().getId()).stream().map(ProgressDto::from).toList();
    }

    /** Courses teaching the skills a student is missing for one job (or, without jobId, for their best-matching jobs). */
    @Transactional(readOnly = true)
    public RecommendationDto recommended(Long jobId) {
        StudentProfile sp = access.currentStudent();
        Set<String> missing = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (jobId != null) {
            Job j = jobs.findById(jobId).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
            EligibilityResult r = eligibility.evaluate(sp, j);
            missing.addAll(r.missingSkills());
        } else {
            for (JobDto d : jobService.recommended(10)) if (d.match() != null) missing.addAll(d.match().missingSkills());
        }
        Set<Long> skillIds = skills.findAll().stream().filter(s -> missing.contains(s.getName())).map(Skill::getId).collect(Collectors.toSet());
        List<Course> found = skillIds.isEmpty() ? List.of() : courses.findBySkillIdInAndActiveTrue(skillIds);
        Set<Long> savedIds = saved.findByStudentIdOrderByCreatedAtDesc(sp.getId()).stream().map(s -> s.getCourse().getId()).collect(Collectors.toSet());
        Map<Long, CourseProgress> prog = progress.findByStudentId(sp.getId()).stream().collect(Collectors.toMap(p -> p.getCourse().getId(), p -> p));
        return new RecommendationDto(new ArrayList<>(missing), found.stream().map(c -> toDto(c, true, savedIds, prog)).toList());
    }

    // ------------------------------------------------------------------ helpers
    private Course find(Long id) { return courses.findById(id).orElseThrow(() -> new ResourceNotFoundException("Course not found")); }

    private CourseDto toDto(Course c, boolean student, Set<Long> savedIds, Map<Long, CourseProgress> prog) {
        if (!student) return CourseDto.from(c, null, null);
        CourseProgress p = prog.get(c.getId());
        return CourseDto.from(c, savedIds.contains(c.getId()), p == null ? null : ProgressDto.from(p));
    }

    private void apply(Course c, CourseRequest req) {
        c.setTitle(req.title().trim());
        c.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        c.setCategory(req.category());
        if (req.skill() == null || req.skill().isBlank()) {
            c.setSkill(null);
        } else {
            final String name = req.skill().trim();
            c.setSkill(skills.findByNameIgnoreCase(name).orElseGet(() -> skills.save(new Skill(name, SkillCategory.TECHNICAL))));
        }
        c.setCourseUrl(req.courseUrl() == null || req.courseUrl().isBlank() ? null : req.courseUrl().trim());
        c.setDurationHours(req.durationHours());
        c.setDifficulty(req.difficulty());
        c.setInstructor(req.instructor() == null || req.instructor().isBlank() ? null : req.instructor().trim());
        c.setCareerRelevance(req.careerRelevance() == null || req.careerRelevance().isBlank() ? null : req.careerRelevance().trim());
        c.setTotalLessons(req.totalLessons());
        if (req.active() != null) c.setActive(req.active());
    }
}
