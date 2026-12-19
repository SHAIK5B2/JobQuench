package com.jobquench.service;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/** Sends HTML + plain-text e-mail through Spring Mail when app.mail.enabled=true and SMTP credentials are configured. */
@Service
@Slf4j
public class EmailService {
    private final ObjectProvider<JavaMailSender> senderProvider;
    private final SettingsService settings;
    private final boolean enabled;
    private final String from;
    private final String frontendUrl;
    private final String smtpHost;

    public EmailService(ObjectProvider<JavaMailSender> senderProvider, SettingsService settings,
                        @Value("${app.mail.enabled:false}") boolean enabled,
                        @Value("${app.mail.from:no-reply@jobquench.local}") String from,
                        @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                        @Value("${spring.mail.host:}") String smtpHost) {
        this.senderProvider = senderProvider;
        this.settings = settings;
        this.enabled = enabled;
        this.from = from;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        this.smtpHost = smtpHost;
    }

    public boolean isEnabled() { return enabled; }
    public String getFrom() { return from; }
    public String getSmtpHost() { return smtpHost; }

    /** Critical mail (activation, password reset) is sent regardless of the notification toggle. */
    @Async
    public void send(String to, String subject, String body) {
        try {
            deliver(to, subject, body, html(subject, body, null));
        } catch (Exception e) {
            log.error("Failed to send e-mail to {}: {}", to, e.getMessage());
        }
    }

    /** Notification mail honours the admin "notification.email.enabled" switch. The caller checks the user's own preference. */
    @Async
    public void sendNotification(String to, String subject, String body, String link) {
        if (!settings.getBoolean(SettingsService.EMAIL_ENABLED)) return;
        try {
            String url = link != null && link.startsWith("/") ? frontendUrl + link : frontendUrl;
            deliver(to, subject, body + "\n\nOpen JobQuench: " + url, html(subject, body, url));
        } catch (Exception e) {
            log.error("Failed to send e-mail to {}: {}", to, e.getMessage());
        }
    }

    /** Synchronous send used by the admin "send test e-mail" button so that the real error can be shown. */
    public void sendTest(String to) throws Exception {
        if (!enabled) throw new IllegalStateException("E-mail is disabled. Set MAIL_ENABLED=true and the SMTP variables, then restart the backend.");
        if (senderProvider.getIfAvailable() == null) throw new IllegalStateException("No SMTP sender is configured.");
        String body = "This is a test message from JobQuench. If you can read it, e-mail notifications are working.";
        deliver(to, "[JobQuench] Test e-mail", body, html("Test e-mail", body, frontendUrl));
    }

    private void deliver(String to, String subject, String text, String htmlBody) throws Exception {
        JavaMailSender sender = senderProvider.getIfAvailable();
        if (!enabled || sender == null) {
            log.info("[mail disabled] To: {} | Subject: {} | Body: {}", to, subject, text);
            return;
        }
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(from);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(text, htmlBody);
        sender.send(message);
    }

    private static String html(String title, String body, String url) {
        String safeTitle = HtmlUtils.htmlEscape(title == null ? "" : title);
        String safeBody = HtmlUtils.htmlEscape(body == null ? "" : body).replace("\n", "<br>");
        String button = url == null ? "" : "<p style=\"margin:24px 0 0\"><a href=\"" + HtmlUtils.htmlEscape(url)
                + "\" style=\"background:#0d47a1;color:#ffffff;text-decoration:none;padding:10px 20px;border-radius:6px;display:inline-block\">Open JobQuench</a></p>";
        return "<!DOCTYPE html><html><body style=\"margin:0;background:#f4f6fb;font-family:Segoe UI,Arial,sans-serif;color:#212529\">"
                + "<div style=\"max-width:600px;margin:0 auto;padding:24px\">"
                + "<div style=\"background:#0d47a1;color:#ffffff;padding:16px 24px;border-radius:8px 8px 0 0;font-size:20px;font-weight:600\">JobQuench</div>"
                + "<div style=\"background:#ffffff;padding:24px;border-radius:0 0 8px 8px;line-height:1.5\">"
                + "<h2 style=\"margin:0 0 12px;font-size:18px\">" + safeTitle + "</h2><div>" + safeBody + "</div>" + button + "</div>"
                + "<p style=\"color:#6c757d;font-size:12px;text-align:center;margin-top:16px\">You receive this because you have a JobQuench account. "
                + "You can turn e-mail notifications off in your account menu.</p></div></body></html>";
    }
}
