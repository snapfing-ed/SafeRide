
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

        // ─── 1. Seed an admin directly via repository — not through the
        // public /auth/register endpoint. Whether that endpoint currently
        // lets a caller self-assign ADMIN is an open question worth its
        // own error-handling test; this test shouldn't depend on the
        // answer either way.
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

        // ─── 2. Register + login the rider through the real public
        // endpoint — this part IS the thing under test.
        String riderEmail = "rider+journey@saferide.test";
        registerUser(riderEmail, "RiderPass123!", "Journey", "Rider", "+260911111111", "RIDER");
        String riderToken = login(riderEmail, "RiderPass123!");

        // ─── 3. Rider submits profile — starts PENDING
        mockMvc.perform(post("/api/v1/rider/register")
                        .header("Authorization", "Bearer " + riderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licenseNumber\":\"LIC-JOURNEY-001\"}"))
                .andExpect(status().isCreated());

        // ─── 4. Rider cannot go online yet — still PENDING
        mockMvc.perform(post("/api/v1/rider/online")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().is4xxClientError());

        // ─── 5. Admin approves — fetched via repository since we don't
        // have AdminRiderSummaryResponse's field names confirmed
        RiderProfile profile = riderProfileRepository
                .findByUserId(userRepository.findByEmail(riderEmail).orElseThrow().getId())
                .orElseThrow();

        mockMvc.perform(post("/api/v1/admin/riders/" + profile.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // ─── 6. Rider goes online — should succeed now that they're APPROVED
        mockMvc.perform(post("/api/v1/rider/online")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        // NOTE: deliberately not testing proximity-based matching here —
        // the Haversine nearby-search needs lastKnownLatitude/Longitude
        // populated via an actual location ping, which this journey
        // doesn't exercise. Customer accepts by direct ride ID below,
        // sidestepping discovery so this test stays focused on
        // verification -> ride lifecycle -> rating.

        // ─── 7. Customer registers, requests a ride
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

        // ─── 8. Rider accepts, starts, completes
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

        // ─── 9. Customer rates the ride
        mockMvc.perform(post("/api/v1/rides/" + rideId + "/rate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5,\"review\":\"Smooth ride, on time.\"}"))
                .andExpect(status().isCreated());

        // ─── 10. Verify the rider's average actually updated. Plain-mean
        // recompute (Week 6 design) — with exactly one rating, average
        // should equal that rating.
        // ASSUMPTION: RiderProfile.totalRides is incremented by rating,
        // not by ride completion. If this assertion fails, that tells us
        // which one it actually tracks — not a wasted run either way.
        RiderProfile updated = riderProfileRepository.findById(profile.getId()).orElseThrow();
        assertThat(updated.getAverageRating().intValue()).isEqualTo(5);
        assertThat(updated.getTotalRides()).isEqualTo(1);
    }

    // ─── Helpers ────────────────────────────────────────────────────────

    private void registerUser(String email, String password, String firstName,
                               String lastName, String phone, String role) throws Exception {
        String body = """
                {"firstName":"%s","lastName":"%s","email":"%s","password":"%s","phone":"%s","role":"%s"}
                """.formatted(firstName, lastName, email, password, phone, role);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private String login(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);

        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response).path("data").path("accessToken").asText();
    }
}
