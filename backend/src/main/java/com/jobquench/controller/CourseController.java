package com.jobquench.controller;

import com.jobquench.dto.CourseDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.CourseCategory;
import com.jobquench.entity.enums.CourseLevel;
import com.jobquench.service.CourseService;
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
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {
    private static final Set<String> SORTS = Set.of("id", "title", "category", "difficulty", "durationHours", "createdAt");
    private final CourseService service;

    @GetMapping
    public PageResponse<CourseDto> list(@RequestParam(required = false) String q, @RequestParam(required = false) CourseCategory category,
                                        @RequestParam(required = false) CourseLevel difficulty, @RequestParam(required = false) String skill,
                                        @RequestParam(defaultValue = "false") boolean savedOnly,
                                        @RequestParam(defaultValue = "false") boolean inProgress,
                                        @RequestParam(defaultValue = "false") boolean completed,
                                        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "9") int size,
                                        @RequestParam(required = false) String sort) {
        return service.list(q, category, difficulty, skill, savedOnly, inProgress, completed,
                PageUtil.of(page, size, sort, "title", Sort.Direction.ASC, SORTS));
    }

    @GetMapping("/progress")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ProgressDto> progress() { return service.myProgress(); }

    @GetMapping("/recommended")
    @PreAuthorize("hasRole('STUDENT')")
    public RecommendationDto recommended(@RequestParam(required = false) Long jobId) { return service.recommended(jobId); }

    @GetMapping("/{id}")
    public CourseDto get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<CourseDto> create(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public CourseDto update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Course removed");
    }

    @PostMapping("/{id}/save")
    @PreAuthorize("hasRole('STUDENT')")
    public CourseDto save(@PathVariable Long id) { return service.save(id); }

    @DeleteMapping("/{id}/save")
    @PreAuthorize("hasRole('STUDENT')")
    public CourseDto unsave(@PathVariable Long id) { return service.unsave(id); }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public ProgressDto start(@PathVariable Long id) { return service.start(id); }

    @PostMapping("/{id}/lessons/complete")
    @PreAuthorize("hasRole('STUDENT')")
    public ProgressDto completeLesson(@PathVariable Long id) { return service.completeLesson(id); }
}
