package com.jobquench.security;

import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {
    private SecurityUtils() { }

    public static Optional<UserPrincipal> currentPrincipalOpt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal p) return Optional.of(p);
        return Optional.empty();
    }

    public static UserPrincipal currentPrincipal() {
        return currentPrincipalOpt().orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    public static Long currentUserId() { return currentPrincipal().getId(); }

    public static boolean hasRole(RoleName role) {
        return currentPrincipalOpt().map(p -> p.hasRole(role)).orElse(false);
    }

    public static boolean isStaff() { return hasRole(RoleName.PLACEMENT_OFFICER) || hasRole(RoleName.ADMIN); }
}
