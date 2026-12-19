package com.jobquench.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthorizationIntegrationTest extends IntegrationTestBase {

    @Test
    void studentCannotUseAdminOrReportEndpoints() throws Exception {
        String[] s = registerStudent();
        mvc.perform(auth(get("/api/admin/users"), s[1])).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/admin/stats"), s[1])).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/reports/overview"), s[1])).andExpect(status().isForbidden());
    }

    @Test
    void studentCannotViewAnotherStudentsProfile() throws Exception {
        String[] a = registerStudent();
        String[] b = registerStudent();
        long bId = read(mvc.perform(auth(get("/api/students/me"), b[1])).andExpect(status().isOk()).andReturn()).get("id").asLong();
        mvc.perform(auth(get("/api/students/" + bId), a[1])).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/students/" + bId), b[1])).andExpect(status().isOk());
    }

    @Test
    void recruiterCannotApproveJobsOrVerifyCompanies() throws Exception {
        String company = unique("Co");
        String[] r = registerRecruiter(company);
        String officer = officerToken();
        long companyId = createApprovedCompany(officer, company, r[1]);
        mvc.perform(withBody(post("/api/companies/" + companyId + "/verify"), r[1], map("approved", true))).andExpect(status().isForbidden());
        long jobId = createOpenJob(r[1], officer, 6.0, List.of("Java"));
        mvc.perform(withBody(post("/api/jobs/" + jobId + "/approve"), r[1], map("remarks", "self approve"))).andExpect(status().isForbidden());
    }

    @Test
    void recruiterCannotSeeApplicantsOfAnotherCompany() throws Exception {
        String officer = officerToken();
        String c1 = unique("CoA"), c2 = unique("CoB");
        String[] r1 = registerRecruiter(c1);
        String[] r2 = registerRecruiter(c2);
        createApprovedCompany(officer, c1, r1[1]);
        createApprovedCompany(officer, c2, r2[1]);
        long jobOfFirst = createOpenJob(r1[1], officer, 6.0, List.of("Java"));
        mvc.perform(auth(get("/api/applications/job/" + jobOfFirst), r2[1])).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/applications/job/" + jobOfFirst), r1[1])).andExpect(status().isOk());
    }

    @Test
    void officerCannotUseAdminOnlyUserManagement() throws Exception {
        mvc.perform(auth(get("/api/admin/users"), officerToken())).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/admin/users"), adminToken())).andExpect(status().isOk());
    }

    @Test
    void adminCannotDeactivateOwnAccount() throws Exception {
        String token = adminToken();
        JsonNode me = read(mvc.perform(auth(get("/api/auth/me"), token)).andExpect(status().isOk()).andReturn());
        mvc.perform(withBody(put("/api/admin/users/" + me.get("id").asLong() + "/status"), token, map("status", "INACTIVE")))
                .andExpect(status().isBadRequest());
    }
}
