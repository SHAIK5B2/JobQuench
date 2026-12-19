package com.jobquench.service;

import com.jobquench.entity.AuditLog;
import com.jobquench.repository.AuditLogRepository;
import com.jobquench.security.SecurityUtils;
import com.jobquench.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repository;

    /** Records an audit entry for the currently authenticated user (or "system" when unauthenticated). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String action, String entityType, Long entityId, String details) {
        UserPrincipal p = SecurityUtils.currentPrincipalOpt().orElse(null);
        save(p == null ? null : p.getId(), p == null ? "system" : p.getEmail(), action, entityType, entityId, details);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAs(Long userId, String email, String action, String entityType, Long entityId, String details) {
        save(userId, email, action, entityType, entityId, details);
    }

    private void save(Long userId, String email, String action, String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setUserEmail(email);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 1000 ? details.substring(0, 1000) : details);
        log.setIpAddress(clientIp());
        repository.save(log);
    }

    private String clientIp() {
        try {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest req = attrs.getRequest();
                String fwd = req.getHeader("X-Forwarded-For");
                return fwd != null && !fwd.isBlank() ? fwd.split(",")[0].trim() : req.getRemoteAddr();
            }
        } catch (Exception ignored) {
            // outside of a request (scheduler)
        }
        return null;
    }
}
