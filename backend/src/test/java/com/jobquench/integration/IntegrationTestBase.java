package com.jobquench.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared helpers: every test creates its own uniquely named users so tests never depend on each other. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {
    protected static final String PASSWORD = "Test@1234";
    protected static final String ADMIN_EMAIL = "admin@test.com";
    protected static final String ADMIN_PASSWORD = "Admin@12345";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;

    protected static String unique(String prefix) { return prefix + "." + UUID.randomUUID().toString().substring(0, 8); }

    protected JsonNode read(MvcResult r) throws Exception { return json.readTree(r.getResponse().getContentAsString()); }

    protected MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder b, String token, Object body) throws Exception {
        b.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return b;
    }

    protected MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder b, String token) {
        return token == null ? b : b.header("Authorization", "Bearer " + token);
    }

    protected Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    protected long firstDepartmentId() throws Exception {
        JsonNode list = read(mvc.perform(get("/api/lookups/departments")).andExpect(status().isOk()).andReturn());
        return list.get(0).get("id").asLong();
    }

    protected String login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(withBody(post("/api/auth/login"), null, map("email", email, "password", password)))
                .andExpect(status().isOk()).andReturn();
        return read(r).get("token").asText();
    }

    protected String adminToken() throws Exception { return login(ADMIN_EMAIL, ADMIN_PASSWORD); }

    /** Registers a student and returns {email, token}. */
    protected String[] registerStudent() throws Exception {
        String email = unique("student") + "@test.com";
        mvc.perform(withBody(post("/api/auth/register"), null, map("fullName", "Test Student", "email", email, "password", PASSWORD,
                "role", "STUDENT", "registrationNumber", unique("REG"), "departmentId", firstDepartmentId(), "graduationYear", 2026)))
                .andExpect(status().isCreated());
        return new String[]{email, login(email, PASSWORD)};
    }

    protected String[] registerRecruiter(String companyName) throws Exception {
        String email = unique("recruiter") + "@test.com";
        mvc.perform(withBody(post("/api/auth/register"), null, map("fullName", "Test Recruiter", "email", email, "password", PASSWORD,
                "role", "RECRUITER", "companyName", companyName)))
                .andExpect(status().isCreated());
        return new String[]{email, login(email, PASSWORD)};
    }

    /** Admin creates a placement officer account and the officer's token is returned. */
    protected String officerToken() throws Exception {
        String email = unique("officer") + "@test.com";
        mvc.perform(withBody(post("/api/admin/users"), adminToken(), map("email", email, "fullName", "Test Officer", "password", PASSWORD,
                "role", "PLACEMENT_OFFICER"))).andExpect(status().isCreated());
        return login(email, PASSWORD);
    }

    /** Completes the logged-in student's profile so that profile-based rules can be exercised. */
    protected void completeProfile(String token, double cgpa, int backlogs, List<String> skills) throws Exception {
        List<Map<String, Object>> skillInputs = skills.stream().map(s -> map("name", s, "proficiency", 3)).toList();
        mvc.perform(withBody(put("/api/students/me"), token, map("fullName", "Test Student", "registrationNumber", unique("R"),
                "departmentId", firstDepartmentId(), "degree", "B.E", "graduationYear", 2026, "cgpa", cgpa, "backlogCount", backlogs,
                "skills", skillInputs))).andExpect(status().isOk());

        JsonNode student = read(mvc.perform(auth(get("/api/students/me"), token)).andExpect(status().isOk()).andReturn());
        long studentId = student.get("id").asLong();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document();
        PdfWriter.getInstance(document, out);
        document.open();
        document.add(new Paragraph("Test Student"));
        document.add(new Paragraph("Education 2021 - 2025"));
        document.add(new Paragraph("Skills Java Spring Boot SQL"));
        document.close();

        MockMultipartFile resume = new MockMultipartFile("file", "resume.pdf", "application/pdf", out.toByteArray());
        mvc.perform(multipart("/api/students/" + studentId + "/resume")
                        .file(resume)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated());
    }

    protected long createApprovedCompany(String officerToken, String companyName, String recruiterToken) throws Exception {
        JsonNode mine = read(mvc.perform(auth(get("/api/companies/my"), recruiterToken)).andExpect(status().isOk()).andReturn());
        long id = mine.get("id").asLong();
        mvc.perform(withBody(post("/api/companies/" + id + "/verify"), officerToken, map("approved", true, "remarks", "Verified in test")))
                .andExpect(status().isOk());
        return id;
    }

    /** Creates a job as the recruiter, has the officer approve it, and returns its id. */
    protected long createOpenJob(String recruiterToken, String officerToken, double minCgpa, List<String> skills) throws Exception {
        Map<String, Object> body = map("title", "Backend Developer " + unique("j"), "description", "Build and maintain backend services for the platform.",
                "employmentType", "FULL_TIME", "applicationDeadline", LocalDateTime.now().plusDays(10).withNano(0).toString(), "vacancies", 3,
                "minCgpa", minCgpa, "graduationYear", 2026, "requiredSkills", skills, "submit", true);
        long jobId = read(mvc.perform(withBody(post("/api/jobs"), recruiterToken, body)).andExpect(status().isCreated()).andReturn()).get("id").asLong();
        mvc.perform(withBody(post("/api/jobs/" + jobId + "/approve"), officerToken, map("remarks", "ok", "publishNow", true))).andExpect(status().isOk());
        return jobId;
    }
}
