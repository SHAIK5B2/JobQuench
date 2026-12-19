package com.jobquench.controller;

import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.NotificationDto;
import com.jobquench.dto.PageResponse;
import com.jobquench.security.SecurityUtils;
import com.jobquench.service.AuditService;
import com.jobquench.service.NotificationService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;
    private final AuditService audit;

    @GetMapping
    public PageResponse<NotificationDto> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
                                              @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return service.list(SecurityUtils.currentUserId(), unreadOnly,
                PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt")));
    }

    @GetMapping("/count")
    public Map<String, Long> count() {
        return Map.of("unread", service.unreadCount(SecurityUtils.currentUserId()));
    }

    @PutMapping("/{id}/read")
    public NotificationDto read(@PathVariable Long id) {
        return service.markRead(SecurityUtils.currentUserId(), id);
    }

    @PutMapping("/read-all")
    public Map<String, Integer> readAll() {
        return Map.of("updated", service.markAllRead(SecurityUtils.currentUserId()));
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(SecurityUtils.currentUserId(), id);
        return new MessageResponse("Notification deleted");
    }

    @PostMapping("/broadcast")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public Map<String, Object> broadcast(@Valid @RequestBody NotificationDto.BroadcastRequest request) {
        int sent = service.broadcast(request.role(), request.title(), request.message());
        audit.log("NOTIFICATION_BROADCAST", "Notification", null, "Role=" + request.role() + ", recipients=" + sent);
        return Map.of("sent", sent);
    }
}
