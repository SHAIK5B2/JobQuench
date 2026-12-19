package com.jobquench.controller;

import com.jobquench.service.DashboardService;
import com.jobquench.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService service;
    private final SettingsService settings;

    @GetMapping
    public Map<String, Object> dashboard() {
        Map<String, Object> m = service.current();
        m.put("announcement", settings.get(SettingsService.BANNER));
        return m;
    }
}
