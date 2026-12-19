package com.jobquench.controller;

import com.jobquench.dto.ResumeAnalysisDtos.AnalyzeRequest;
import com.jobquench.dto.ResumeAnalysisDtos.ResumeAnalysis;
import com.jobquench.service.ResumeAnalyzerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeAnalyzerController {
    private final ResumeAnalyzerService service;

    @PostMapping("/{id}/analyze")
    @PreAuthorize("hasAnyRole('STUDENT','PLACEMENT_OFFICER','ADMIN')")
    public ResumeAnalysis analyze(@PathVariable Long id, @RequestBody(required = false) AnalyzeRequest request) {
        return service.analyze(id, request);
    }
}
