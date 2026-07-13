package com.saferide.backend.integration;

import com.saferide.backend.BaseIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Error handling, batch 1: auth-layer failures.
 */
@DisplayName("Error handling — auth")
class AuthErrorHandlingIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("Registering with an already-used email returns 400")
    void registerDuplicateEmail() throws Exception {
        String email = "duplicate+errhandling@saferide.test";
        String password = "Password1";

        registerUser(email, password, "First", "Attempt", "+260970000030", "CUSTOMER");

        String secondBody = """
                {"firstName":"Second","lastName":"Attempt","email":"%s","password":"%s","phone":"+260970000031","role":"CUSTOMER"}
                """.formatted(email, password);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("already exists")));
    }

    @Test
    @DisplayName("Logging in with a wrong password returns 401, not 500")
    void loginInvalidCredentials() throws Exception {
        String email = "wrongpass+errhandling@saferide.test";
        String correctPassword = "Password1";

        registerUser(email, correctPassword, "Wrong", "Password", "+260970000032", "CUSTOMER");

        String loginBody = """
                {"email":"%s","password":"TotallyWrongPassword1"}
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Invalid email or password."));
    }

    @Test
    @DisplayName("Hitting a protected endpoint without a token returns 401")
    void accessProtectedEndpointWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(
                        "Authentication required. Please provide a valid Bearer token."));
    }
}
