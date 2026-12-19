package com.jobquench.integration;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    void applicationContextAndDatabaseStart() throws Exception {
        // the seeded reference data proves the context, the database and the initializer all work
        mvc.perform(get("/api/lookups/departments")).andExpect(status().isOk()).andExpect(jsonPath("$", not(empty())));
    }

    @Test
    void studentCanRegisterAndLogin() throws Exception {
        String[] s = registerStudent();
        mvc.perform(auth(get("/api/auth/me"), s[1])).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(s[0])).andExpect(jsonPath("$.roles[0]").value("STUDENT"));
    }

    @Test
    void duplicateEmailIsRejectedWith409() throws Exception {
        String[] s = registerStudent();
        mvc.perform(withBody(post("/api/auth/register"), null, map("fullName", "Dup", "email", s[0], "password", PASSWORD, "role", "STUDENT",
                "registrationNumber", unique("REG"), "departmentId", firstDepartmentId(), "graduationYear", 2026)))
                .andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordIsRejectedWith401() throws Exception {
        String[] s = registerStudent();
        mvc.perform(withBody(post("/api/auth/login"), null, map("email", s[0], "password", "Wrong@1234"))).andExpect(status().isUnauthorized());
    }

    @Test
    void weakPasswordAndBadEmailFailValidation() throws Exception {
        mvc.perform(withBody(post("/api/auth/register"), null, map("fullName", "X", "email", "not-an-email", "password", "short", "role", "STUDENT")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors", notNullValue()));
    }

    @Test
    void privilegedRolesCannotBeSelfRegistered() throws Exception {
        for (String role : new String[]{"ADMIN", "PLACEMENT_OFFICER"}) {
            mvc.perform(withBody(post("/api/auth/register"), null, map("fullName", "Evil", "email", unique("evil") + "@test.com",
                    "password", PASSWORD, "role", role))).andExpect(status().isForbidden());
        }
    }

    @Test
    void protectedEndpointsRequireAToken() throws Exception {
        mvc.perform(get("/api/students/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/auth/me"), "not.a.token")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutInvalidatesTheToken() throws Exception {
        String[] s = registerStudent();
        mvc.perform(auth(post("/api/auth/logout"), s[1])).andExpect(status().isOk());
        mvc.perform(auth(get("/api/auth/me"), s[1])).andExpect(status().isUnauthorized());
    }

    @Test
    void bootstrapAdministratorCanLogin() throws Exception {
        mvc.perform(withBody(post("/api/auth/login"), null, map("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.roles[0]").value("ADMIN"));
    }
}
