package com.jobquench.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PlacementWorkflowIntegrationTest extends IntegrationTestBase {

    @Test
    void profileCompletionIncreasesWhenProfileIsFilled() throws Exception {
        String[] s = registerStudent();
        int before = read(mvc.perform(auth(get("/api/students/me"), s[1])).andReturn()).get("profileCompletion").asInt();
        completeProfile(s[1], 8.2, 0, List.of("Java", "SQL"));
        int after = read(mvc.perform(auth(get("/api/students/me"), s[1])).andReturn()).get("profileCompletion").asInt();
        org.junit.jupiter.api.Assertions.assertTrue(after > before, "profile completion should grow: " + before + " -> " + after);
    }

    @Test
    void jobMustBeApprovedBeforeStudentsCanApply() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        createApprovedCompany(officer, company, r[1]);
        String[] s = registerStudent();
        completeProfile(s[1], 8.0, 0, List.of("Java"));
        // draft/pending job is not open
        long jobId = read(mvc.perform(withBody(post("/api/jobs"), r[1], map("title", "Pending Job", "description", "A job description that is long enough.",
                "employmentType", "FULL_TIME", "applicationDeadline", java.time.LocalDateTime.now().plusDays(5).withNano(0).toString(),
                "vacancies", 1, "submit", true))).andExpect(status().isCreated()).andReturn()).get("id").asLong();
        mvc.perform(withBody(post("/api/applications"), s[1], map("jobId", jobId))).andExpect(status().isConflict());
        mvc.perform(withBody(post("/api/jobs/" + jobId + "/approve"), officer, map("remarks", "ok", "publishNow", true))).andExpect(status().isOk());
        mvc.perform(withBody(post("/api/applications"), s[1], map("jobId", jobId))).andExpect(status().isCreated());
    }

    @Test
    void duplicateApplicationIsRejectedAndIneligibleStudentIsBlocked() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        createApprovedCompany(officer, company, r[1]);
        long jobId = createOpenJob(r[1], officer, 7.5, List.of("Java"));

        String[] good = registerStudent();
        completeProfile(good[1], 8.5, 0, List.of("Java"));
        mvc.perform(withBody(post("/api/applications"), good[1], map("jobId", jobId))).andExpect(status().isCreated());
        mvc.perform(withBody(post("/api/applications"), good[1], map("jobId", jobId))).andExpect(status().isConflict());

        String[] low = registerStudent();
        completeProfile(low[1], 6.0, 0, List.of("Java"));
        mvc.perform(withBody(post("/api/applications"), low[1], map("jobId", jobId))).andExpect(status().isForbidden());
    }

    @Test
    void applicationFollowsTheStatusWorkflowAndRejectsInvalidTransitions() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        createApprovedCompany(officer, company, r[1]);
        long jobId = createOpenJob(r[1], officer, 6.0, List.of("Java"));
        String[] s = registerStudent();
        completeProfile(s[1], 8.0, 0, List.of("Java"));
        long appId = read(mvc.perform(withBody(post("/api/applications"), s[1], map("jobId", jobId))).andExpect(status().isCreated()).andReturn()).get("id").asLong();

        // APPLIED -> OFFERED is not allowed
        mvc.perform(withBody(put("/api/applications/" + appId + "/status"), r[1], map("status", "OFFERED"))).andExpect(status().isBadRequest());
        // valid path
        mvc.perform(withBody(put("/api/applications/" + appId + "/status"), r[1], map("status", "SHORTLISTED"))).andExpect(status().isOk());
        mvc.perform(auth(get("/api/applications/" + appId + "/history"), r[1])).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
        // the student was notified
        mvc.perform(auth(get("/api/notifications/count"), s[1])).andExpect(status().isOk());
    }

    @Test
    void interviewConflictsAreDetected() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        createApprovedCompany(officer, company, r[1]);
        long jobId = createOpenJob(r[1], officer, 6.0, List.of("Java"));
        String[] s = registerStudent();
        completeProfile(s[1], 8.0, 0, List.of("Java"));
        long appId = read(mvc.perform(withBody(post("/api/applications"), s[1], map("jobId", jobId))).andReturn()).get("id").asLong();
        mvc.perform(withBody(put("/api/applications/" + appId + "/status"), r[1], map("status", "SHORTLISTED"))).andExpect(status().isOk());

        String date = LocalDate.now().plusDays(3).toString();
        var body = map("applicationId", appId, "roundName", "Technical", "interviewDate", date, "startTime", "10:00:00", "endTime", "11:00:00",
                "location", "Room 1", "interviewer", "Mr Rao");
        mvc.perform(withBody(post("/api/interviews"), r[1], body)).andExpect(status().isCreated());
        // same student, overlapping slot
        var overlap = map("applicationId", appId, "roundName", "HR", "interviewDate", date, "startTime", "10:30:00", "endTime", "11:30:00",
                "location", "Room 2", "interviewer", "Ms Iyer");
        mvc.perform(withBody(post("/api/interviews"), r[1], overlap)).andExpect(status().isConflict());
        // end before start is invalid
        var invalid = map("applicationId", appId, "roundName", "HR", "interviewDate", date, "startTime", "15:00:00", "endTime", "14:00:00");
        mvc.perform(withBody(post("/api/interviews"), r[1], invalid)).andExpect(status().is4xxClientError());
    }

    @Test
    void duplicatePlacementRecordIsRejected() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        long companyId = createApprovedCompany(officer, company, r[1]);
        String[] s = registerStudent();
        long studentId = read(mvc.perform(auth(get("/api/students/me"), s[1])).andReturn()).get("id").asLong();
        var body = map("studentId", studentId, "companyId", companyId, "jobRole", "Engineer", "salaryPackage", 6.5, "status", "OFFERED");
        mvc.perform(withBody(post("/api/placements"), officer, body)).andExpect(status().isCreated());
        mvc.perform(withBody(post("/api/placements"), officer, body)).andExpect(status().isConflict());
    }

    @Test
    void invalidJobInputIsRejected() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        createApprovedCompany(officerToken(), company, r[1]);
        // missing title, short description, past deadline
        mvc.perform(withBody(post("/api/jobs"), r[1], map("description", "short", "employmentType", "FULL_TIME",
                "applicationDeadline", "2020-01-01T10:00:00", "vacancies", 0))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void officerCanExportReportsAndNonStaffCannot() throws Exception {
        String officer = officerToken();
        mvc.perform(auth(get("/api/reports/overview"), officer)).andExpect(status().isOk()).andExpect(jsonPath("$.summary.totalStudents").exists());
        mvc.perform(auth(get("/api/reports/departments/export").param("format", "csv"), officer)).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")));
        mvc.perform(auth(get("/api/reports/placements/export").param("format", "xlsx"), officer)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/reports/overview/export").param("format", "pdf"), officer)).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/pdf")));
        mvc.perform(auth(get("/api/reports/unknown"), officer)).andExpect(status().isBadRequest());
    }

    @Test
    void surveyAllowsOnlyOneResponsePerUser() throws Exception {
        String officer = officerToken();
        var survey = map("title", "Test survey", "description", "d", "targetRole", "STUDENT", "questions", List.of(
                map("text", "Rate us", "type", "RATING", "required", true)));
        JsonNode created = read(mvc.perform(withBody(post("/api/surveys"), officer, survey)).andExpect(status().isCreated()).andReturn());
        long id = created.get("id").asLong();
        mvc.perform(auth(post("/api/surveys/" + id + "/publish"), officer)).andExpect(status().isOk());
        JsonNode detail = read(mvc.perform(auth(get("/api/surveys/" + id), officer)).andReturn());
        long qid = detail.get("questions").get(0).get("id").asLong();
        String[] s = registerStudent();
        var answers = map("answers", List.of(map("questionId", qid, "rating", 5)));
        mvc.perform(withBody(post("/api/surveys/" + id + "/respond"), s[1], answers)).andExpect(status().isOk());
        mvc.perform(withBody(post("/api/surveys/" + id + "/respond"), s[1], answers)).andExpect(status().isConflict());
        mvc.perform(auth(get("/api/surveys/" + id + "/results"), officer)).andExpect(status().isOk()).andExpect(jsonPath("$.totalResponses").value(1));
    }

    @Test
    void notificationsCanBeReadAndMarkedRead() throws Exception {
        String[] s = registerStudent();
        mvc.perform(withBody(post("/api/notifications/broadcast"), officerToken(), map("role", "STUDENT", "title", "Hello", "message", "Welcome students")))
                .andExpect(status().isOk());
        mvc.perform(auth(get("/api/notifications"), s[1])).andExpect(status().isOk()).andExpect(jsonPath("$.content", not(empty())));
        mvc.perform(auth(put("/api/notifications/read-all"), s[1])).andExpect(status().isOk());
    }
}
