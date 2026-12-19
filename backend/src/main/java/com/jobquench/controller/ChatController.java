package com.jobquench.controller;

import com.jobquench.dto.ChatDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.security.CustomUserDetailsService;
import com.jobquench.security.SecurityUtils;
import com.jobquench.security.UserPrincipal;
import com.jobquench.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
public class ChatController {
    private final ChatService service;

    @GetMapping("/conversations")
    public List<ConversationDto> conversations() { return service.conversations(SecurityUtils.currentUserId()); }

    @GetMapping("/conversations/{id}/messages")
    public PageResponse<MessageDto> messages(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return service.history(SecurityUtils.currentUserId(), id, page, size);
    }

    @PutMapping("/conversations/{id}/read")
    public Map<String, Integer> read(@PathVariable Long id) {
        return Map.of("read", service.markRead(SecurityUtils.currentUserId(), id));
    }

    @PostMapping("/messages")
    public ResponseEntity<MessageDto> send(@Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.send(SecurityUtils.currentUserId(), request));
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread() { return Map.of("unread", service.unreadCount(SecurityUtils.currentUserId())); }
}

/** STOMP entry point: clients may also send over the socket (/app/chat.send). */
@Controller
@RequiredArgsConstructor
class ChatSocketController {
    private final ChatService service;

    @MessageMapping("/chat.send")
    public void send(@Payload @Valid SendMessageRequest request, Principal principal) {
        if (principal instanceof UsernamePasswordAuthenticationToken token && token.getPrincipal() instanceof UserPrincipal up) {
            service.send(up.getId(), request);
        }
    }
}
