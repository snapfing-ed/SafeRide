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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Rider full journey — register through rating")
class RiderFullJourneyIntegrationTest extends BaseIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired RiderProfileRepository riderProfileRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Rider registers, gets verified, goes online, completes a ride, gets rated")
    void riderFullJourney() throws Exception {

        User admin = User.builder()
                .email("admin+journey@saferide.test")
                .passwordHash(passwordEncoder.encode("AdminPass123!"))
                .firstName("Admin")
                .lastName("User")
                .role(User.Role.ADMIN)
                .active(true)
                .suspended(false)
                .build();
        userRepository.save(admin);
        String adminToken = login("admin+journey@saferide.test", "AdminPass123!");

        String riderEmail = "rider+journey@saferide.test";
        registerUser(riderEmail, "RiderPass123!", "Journey", "Rider", "+260911111111", "RIDER");
        String riderToken = login(riderEmail, "RiderPass123!");

        mockMvc.perform(post("/api/v1/rider/register")
                        .header("Authorization", "Bearer " + riderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licenseNumber\":\"LIC-JOURNEY-001\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/rider/online")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().is4xxClientError());

        RiderProfile profile = riderProfileRepository
                .findByUserId(userRepository.findByEmail(riderEmail).orElseThrow().getId())
                .orElseThrow();

        mockMvc.perform(post("/api/v1/admin/riders/" + profile.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/rider/online")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        String customerEmail = "customer+journey@saferide.test";
        registerUser(customerEmail, "CustPass123!", "Journey", "Customer", "+260922222222", "CUSTOMER");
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
                .andExpect(jsonPath("$.data.status").value("REQUESTED"))
                .andReturn().getResponse().getContentAsString();

        String rideId = objectMapper.readTree(rideResponseJson).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/accept")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/start")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/complete")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/rate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5,\"review\":\"Smooth ride, on time.\"}"))
                .andExpect(status().isCreated());

        RiderProfile updated = riderProfileRepository.findById(profile.getId()).orElseThrow();
        assertThat(updated.getAverageRating().intValue()).isEqualTo(5);
        assertThat(updated.getTotalRides()).isEqualTo(1);
    }
}
