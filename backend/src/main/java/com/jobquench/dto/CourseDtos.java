package com.jobquench.dto;

import com.jobquench.entity.Course;
import com.jobquench.entity.CourseProgress;
import com.jobquench.entity.enums.CourseCategory;
import com.jobquench.entity.enums.CourseLevel;
import com.jobquench.entity.enums.CourseProgressStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class CourseDtos {
    private CourseDtos() { }

    public record CourseRequest(@NotBlank @Size(max = 200) String title, @Size(max = 4000) String description,
                                @NotNull CourseCategory category, @Size(max = 80) String skill,
                                @Pattern(regexp = "^(https?://\\S+)?$", message = "Must be a valid http(s) URL") @Size(max = 400) String courseUrl,
                                @Min(1) @Max(2000) Integer durationHours, @NotNull CourseLevel difficulty,
                                @Size(max = 120) String instructor, @Size(max = 500) String careerRelevance,
                                @NotNull @Min(1) @Max(200) Integer totalLessons, Boolean active) {
    }

    public record ProgressDto(Long courseId, CourseProgressStatus status, int completedLessons, int totalLessons, int percent,
                              LocalDateTime startedAt, LocalDateTime completedAt) {
        public static ProgressDto from(CourseProgress p) {
            int total = p.getCourse().getTotalLessons();
            return new ProgressDto(p.getCourse().getId(), p.getStatus(), p.getCompletedLessons(), total,
                    total == 0 ? 0 : (int) Math.round(p.getCompletedLessons() * 100.0 / total), p.getStartedAt(), p.getCompletedAt());
        }
    }

    public record CourseDto(Long id, String title, String description, CourseCategory category, String skill, String courseUrl,
                            Integer durationHours, CourseLevel difficulty, String instructor, String careerRelevance,
                            Integer totalLessons, boolean active, Boolean saved, ProgressDto progress) {
        public static CourseDto from(Course c, Boolean saved, ProgressDto progress) {
            return new CourseDto(c.getId(), c.getTitle(), c.getDescription(), c.getCategory(), c.getSkill() == null ? null : c.getSkill().getName(),
                    c.getCourseUrl(), c.getDurationHours(), c.getDifficulty(), c.getInstructor(), c.getCareerRelevance(), c.getTotalLessons(),
                    c.isActive(), saved, progress);
        }
    }

    public record RecommendationDto(List<String> missingSkills, List<CourseDto> courses) {
    }
}
