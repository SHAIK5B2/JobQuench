package com.jobquench.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountAndAiIntegrationTest extends IntegrationTestBase {
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @Test
    void avatarCanBeUploadedViewedAndRemoved() throws Exception {
        String[] s = registerStudent();
        mvc.perform(auth(get("/api/users/1/avatar"), s[1])).andExpect(status().isNotFound());

        MockMultipartFile file = new MockMultipartFile("file", "me.png", "image/png", PNG);
        JsonNode user = read(mvc.perform(auth(multipart("/api/account/avatar").file(file), s[1])).andExpect(status().isOk()).andReturn());
        assertTrue(user.get("hasAvatar").asBoolean());
        long id = user.get("id").asLong();

        byte[] served = mvc.perform(auth(get("/api/users/" + id + "/avatar"), s[1])).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertEquals(PNG.length, served.length);
        // another signed-in user may see it, an anonymous visitor may not
        String[] other = registerStudent();
        mvc.perform(auth(get("/api/users/" + id + "/avatar"), other[1])).andExpect(status().isOk());
        mvc.perform(get("/api/users/" + id + "/avatar")).andExpect(status().isUnauthorized());

        JsonNode removed = read(mvc.perform(auth(delete("/api/account/avatar"), s[1])).andExpect(status().isOk()).andReturn());
        assertFalse(removed.get("hasAvatar").asBoolean());
        mvc.perform(auth(get("/api/users/" + id + "/avatar"), s[1])).andExpect(status().isNotFound());
    }

    @Test
    void avatarRejectsNonImages() throws Exception {
        String[] s = registerStudent();
        MockMultipartFile svg = new MockMultipartFile("file", "x.svg", "image/svg+xml", "<svg/>".getBytes());
        mvc.perform(auth(multipart("/api/account/avatar").file(svg), s[1])).andExpect(status().isBadRequest());
        MockMultipartFile exe = new MockMultipartFile("file", "x.exe", "application/octet-stream", new byte[]{1, 2, 3});
        mvc.perform(auth(multipart("/api/account/avatar").file(exe), s[1])).andExpect(status().isBadRequest());
    }

    @Test
    void emailPreferenceDefaultsToOnAndCanBeTurnedOff() throws Exception {
        String[] s = registerStudent();
        JsonNode me = read(mvc.perform(auth(get("/api/auth/me"), s[1])).andExpect(status().isOk()).andReturn());
        assertTrue(me.get("emailNotifications").asBoolean());
        JsonNode off = read(mvc.perform(withBody(put("/api/account/preferences"), s[1], map("emailNotifications", false))).andExpect(status().isOk()).andReturn());
        assertFalse(off.get("emailNotifications").asBoolean());
    }

    @Test
    void aiAssistantReportsDisabledWhenNoApiKeyIsConfigured() throws Exception {
        String[] s = registerStudent();
        JsonNode status = read(mvc.perform(auth(get("/api/ai/status"), s[1])).andExpect(status().isOk()).andReturn());
        assertFalse(status.get("enabled").asBoolean());
        assertTrue(status.get("suggestions").size() > 0);
        mvc.perform(withBody(post("/api/ai/chat"), s[1], map("messages", List.of(map("role", "user", "content", "Hello")))))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(withBody(post("/api/ai/chat"), s[1], map("messages", List.of(map("role", "assistant", "content", "Hi")))))
                .andExpect(status().isBadRequest());
        mvc.perform(withBody(post("/api/ai/chat"), s[1], map("messages", List.of()))).andExpect(status().isBadRequest());
        mvc.perform(withBody(post("/api/ai/chat"), null, map("messages", List.of(map("role", "user", "content", "Hi"))))).andExpect(status().isUnauthorized());
    }

    @Test
    void resumeAnalyzerIsForStudentsAndStaffOnly() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        mvc.perform(withBody(post("/api/resumes/1/analyze"), r[1], map())).andExpect(status().isForbidden());
        String[] s = registerStudent();
        mvc.perform(withBody(post("/api/resumes/999999/analyze"), s[1], map())).andExpect(status().isNotFound());
    }

    @Test
    void jobWithAnOutOfRangePackageGetsAClearMessage() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        createApprovedCompany(officer, company, r[1]);
        var body = map("title", "Developer", "description", "A description that is long enough to pass validation.", "employmentType", "FULL_TIME",
                "salaryPackage", 500000, "applicationDeadline", LocalDateTime.now().plusDays(10).withNano(0).toString(), "vacancies", 1, "submit", false);
        String message = mvc.perform(withBody(post("/api/jobs"), r[1], body)).andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        assertTrue(message.contains("LPA"), message);
    }
}
