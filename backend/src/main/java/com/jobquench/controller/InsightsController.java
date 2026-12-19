package com.jobquench.controller;

import com.jobquench.service.InsightsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/insights")
@RequiredArgsConstructor
public class InsightsController {
    private final InsightsService service;

    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public Map<String, Object> analytics() { return service.analytics(); }

    @GetMapping("/skill-gap")
    @PreAuthorize("hasRole('STUDENT')")
    public Map<String, Object> skillGap() { return service.skillGap(); }
}
