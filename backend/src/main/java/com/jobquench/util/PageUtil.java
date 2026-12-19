package com.jobquench.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PageUtil {
    private PageUtil() { }

    /**
     * Builds a Pageable from request parameters. sort format: "field,asc|desc". Only whitelisted fields are accepted.
     */
    public static Pageable of(int page, int size, String sort, String defaultField, Sort.Direction defaultDir, Set<String> allowed) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        String field = defaultField;
        Sort.Direction dir = defaultDir;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            if (allowed.contains(parts[0].trim())) field = parts[0].trim();
            if (parts.length > 1) {
                dir = "asc".equalsIgnoreCase(parts[1].trim()) ? Sort.Direction.ASC : Sort.Direction.DESC;
            }
        }
        return PageRequest.of(p, s, Sort.by(dir, field));
    }

    public static Pageable of(int page, int size, String sort, Set<String> allowed) {
        return of(page, size, sort, "id", Sort.Direction.DESC, allowed);
    }
}
