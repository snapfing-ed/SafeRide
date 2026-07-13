package com.saferide.backend.integration;

import com.saferide.backend.BaseIntegrationTest;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Customer full journey — request through history")
class CustomerFullJourneyIntegrationTest extends BaseIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired RiderProfileRepository riderProfileRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Customer requests ride, sees it in active, then in history after completion, rates it")
    void customerFullJourney() throws Exception {

        // ─── Setup: admin + approved, online rider ─────────────────────
        User admin = User.builder()
                .email("admin+custjourney@saferide.test")
                .passwordHash(passwordEncoder.encode("AdminPass123!"))
                .firstName("Admin").lastName("User")
                .role(User.Role.ADMIN).active(true).suspended(false)
                .build();
        userRepository.save(admin);
        String adminToken = login("admin+custjourney@saferide.test", "AdminPass123!");

        String riderEmail = "rider+custjourney@saferide.test";
        registerUser(riderEmail, "RiderPass123!", "Cust", "Rider", "+260933333333", "RIDER");
        String riderToken = login(riderEmail, "RiderPass123!");

        mockMvc.perform(post("/api/v1/rider/register")
                        .header("Authorization", "Bearer " + riderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licenseNumber\":\"LIC-CUSTJOURNEY-001\"}"))
                .andExpect(status().isCreated());

        RiderProfile profile = riderProfileRepository
                .findByUserId(userRepository.findByEmail(riderEmail).orElseThrow().getId())
                .orElseThrow();

        mockMvc.perform(post("/api/v1/admin/riders/" + profile.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/rider/online")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        // ─── Customer requests a ride ────────────────────────────────
        String customerEmail = "customer+custjourney@saferide.test";
        registerUser(customerEmail, "CustPass123!", "Cust", "Customer", "+260944444444", "CUSTOMER");
        String customerToken = login(customerEmail, "CustPass123!");

        String rideJson = """
                {
                  "pickupLatitude": -15.4067,
                  "pickupLongitude": 28.2871,
                  "pickupAddress": "Cairo Road, Lusaka"
                }
                """;

        String rideResponseJson = mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rideJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String rideId = objectMapper.readTree(rideResponseJson).path("data").path("id").asText();

        // ─── While REQUESTED, it should show up in the customer's active rides ─
        mockMvc.perform(get("/api/v1/rides/active")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == '" + rideId + "')]").exists());

        // ─── Rider completes the full lifecycle ─────────────────────
        mockMvc.perform(post("/api/v1/rides/" + rideId + "/accept")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/start")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/complete")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        // ─── Once COMPLETED, it should no longer be in active rides ─
        mockMvc.perform(get("/api/v1/rides/active")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == '" + rideId + "')]").doesNotExist());

        // ─── ...and should appear in ride history instead ───────────
        mockMvc.perform(get("/api/v1/rides/history")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == '" + rideId + "')]").exists());

        // ─── Customer can fetch the ride directly ────────────────────
        mockMvc.perform(get("/api/v1/rides/" + rideId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // ─── Rate it ──────────────────────────────────────────────
        mockMvc.perform(post("/api/v1/rides/" + rideId + "/rate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":4,\"review\":\"Good ride.\"}"))
                .andExpect(status().isCreated());
    }
}
