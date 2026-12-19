package com.jobquench.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory blacklist of logged-out token ids (cleared on restart; suitable for a single instance). */
@Service
public class TokenBlacklistService {
    private final Map<String, Long> revoked = new ConcurrentHashMap<>();

    public void revoke(String jti, Date expiry) {
        if (jti != null) revoked.put(jti, expiry == null ? Long.MAX_VALUE : expiry.getTime());
    }

    public boolean isRevoked(String jti) { return jti != null && revoked.containsKey(jti); }

    @Scheduled(fixedDelay = 3_600_000)
    public void purgeExpired() {
        long now = System.currentTimeMillis();
        revoked.entrySet().removeIf(e -> e.getValue() < now);
    }
}
