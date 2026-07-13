package com.saferide.backend.integration;

import com.saferide.backend.BaseIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Error handling, batch 1: rider-layer failures.
 */
@DisplayName("Error handling — rider")
class RiderErrorHandlingIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("Unverified rider trying to go online is rejected with 403")
    void riderGoOnlineWhileUnverified() throws Exception {
        String email = "unverified+errhandling@saferide.test";
        String password = "Password1";

        registerUser(email, password, "Unverified", "Rider", "+260970000033", "RIDER");
        String riderToken = login(email, password);

        String registerProfileBody = """
                {"licenseNumber":"LIC-UNVERIFIED-001"}
                """;

        mockMvc.perform(post("/api/v1/rider/register")
                        .header("Authorization", "Bearer " + riderToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(registerProfileBody))
                .andExpect(status().isCreated());

        // Profile is PENDING at this point — never approved by an admin.
        mockMvc.perform(post("/api/v1/rider/online")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Rider not verified"))
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("PENDING")));
    }
}
