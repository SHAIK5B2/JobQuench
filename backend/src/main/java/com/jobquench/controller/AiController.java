package com.jobquench.controller;

import com.jobquench.dto.AiDtos.*;
import com.jobquench.service.AiAssistantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final AiAssistantService service;

    @GetMapping("/status")
    public AiStatus status() { return service.status(); }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) { return service.chat(request); }
}
