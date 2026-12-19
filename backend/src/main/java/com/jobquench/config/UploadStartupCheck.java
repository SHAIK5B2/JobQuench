package com.jobquench.config;

import com.jobquench.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Once the server is up, reports whether the resume and document files listed in the database can be found on disk,
 * so a wrong upload folder shows up in the console at startup instead of when someone clicks a file.
 * It only reads, and it never stops the application from starting.
 */
@Component
public class UploadStartupCheck {
    private static final Logger log = LoggerFactory.getLogger(UploadStartupCheck.class);

    private final FileStorageService storage;
    private final ObjectProvider<JdbcTemplate> jdbc;

    public UploadStartupCheck(FileStorageService storage, ObjectProvider<JdbcTemplate> jdbc) {
        this.storage = storage;
        this.jdbc = jdbc;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void report() {
        JdbcTemplate template = jdbc.getIfAvailable();
        if (template == null) return;
        check(template, "resume", "select stored_name from resumes");
        check(template, "document", "select stored_name from documents");
    }

    private void check(JdbcTemplate template, String what, String sql) {
        try {
            List<String> names = template.queryForList(sql, String.class);
            List<String> missing = names.stream().filter(n -> !storage.exists(n)).toList();
            if (missing.isEmpty()) {
                log.info("Stored files check: all {} {} file(s) listed in the database were found.", names.size(), what);
                return;
            }
            log.warn("Stored files check: {} of {} {} file(s) listed in the database are missing on disk (for example {}). "
                            + "Upload directory: {}. If an earlier copy of the project saved them, set UPLOAD_LEGACY_DIRS to that "
                            + "copy's uploads folder and open the file again; otherwise ask the owners to upload them again.",
                    missing.size(), names.size(), what, missing.get(0), storage.getRoot());
        } catch (RuntimeException e) {
            log.debug("Stored files check skipped for {}: {}", what, e.toString());
        }
    }
}
