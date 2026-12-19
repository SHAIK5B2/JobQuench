package com.jobquench.controller;

import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.dto.SurveyDtos.*;
import com.jobquench.entity.enums.SurveyStatus;
import com.jobquench.service.SurveyService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SurveyController {
    private final SurveyService service;

    @GetMapping("/surveys")
    public PageResponse<SurveyDto> list(@RequestParam(required = false) SurveyStatus status, @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "10") int size) {
        return service.list(status, PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt", "title", "deadline")));
    }

    @GetMapping("/surveys/{id}")
    public SurveyDto get(@PathVariable Long id) { return service.get(id); }

    @PostMapping("/surveys")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<SurveyDto> create(@Valid @RequestBody SurveyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/surveys/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public SurveyDto update(@PathVariable Long id, @Valid @RequestBody SurveyRequest request) { return service.update(id, request); }

    @PostMapping("/surveys/{id}/publish")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public SurveyDto publish(@PathVariable Long id) { return service.publish(id); }

    @PostMapping("/surveys/{id}/close")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public SurveyDto close(@PathVariable Long id) { return service.close(id); }

    @DeleteMapping("/surveys/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Survey deleted");
    }

    @PostMapping("/surveys/{id}/respond")
    public MessageResponse respond(@PathVariable Long id, @Valid @RequestBody SubmitRequest request) {
        service.submit(id, request);
        return new MessageResponse("Thank you, your response was recorded");
    }

    @GetMapping("/surveys/{id}/results")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public SurveyResults results(@PathVariable Long id) { return service.results(id); }

    @PostMapping("/feedback")
    public ResponseEntity<FeedbackDto> feedback(@Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.submitFeedback(request));
    }

    @GetMapping("/feedback/my")
    public List<FeedbackDto> myFeedback() { return service.myFeedback(); }

    @GetMapping("/feedback")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<FeedbackDto> allFeedback(@RequestParam(required = false) String category, @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return service.allFeedback(category, PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt", "rating")));
    }
}
