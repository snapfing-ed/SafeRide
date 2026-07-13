package com.saferide.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.saferide.backend.BaseIntegrationTest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Error handling, batch 2: rating-layer failures.
 */
@DisplayName("Error handling — rating")
class RatingErrorHandlingIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private RiderProfileRepository riderProfileRepository;

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("Rating a non-completed ride returns 400")
    void rateRideNotCompleted() throws Exception {
        String customerToken = registerAndLogin("customer+notcomplete@saferide.test", "CUSTOMER",
                "+260970000040");
        String riderEmail = "rider+notcomplete@saferide.test";
        String riderToken = registerAndLogin(riderEmail, "RIDER", "+260970000041");
        approveAndPutOnline(riderEmail, "LIC-NOTCOMPLETE-001");

        String rideId = requestRide(customerToken, "-15.41660000", "28.28710000", "Cairo Road, Lusaka");

        // Accept only — deliberately NOT started or completed.
        mockMvc.perform(post("/api/v1/rides/" + rideId + "/accept")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/rate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"score":5,"review":"Great ride"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        org.hamcrest.Matchers.containsString("Only completed rides can be rated")));
    }

    @Test
    @DisplayName("Rating someone else's ride returns 403")
    void rateRideByNonParticipant() throws Exception {
        String customerToken = registerAndLogin("customer+ratingowner@saferide.test", "CUSTOMER",
                "+260970000042");
        String strangerToken = registerAndLogin("stranger+rating@saferide.test", "CUSTOMER",
                "+260970000043");
        String riderEmail = "rider+ratingowner@saferide.test";
        String riderToken = registerAndLogin(riderEmail, "RIDER", "+260970000044");
        approveAndPutOnline(riderEmail, "LIC-RATINGOWNER-001");

        String rideId = completeFullRide(customerToken, riderToken);

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/rate")
                        .header("Authorization", "Bearer " + strangerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"score":5,"review":"Not my ride to rate"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"))
                .andExpect(jsonPath("$.error").value(
                        org.hamcrest.Matchers.containsString("Only the customer on this ride can rate it")));
    }

    @Test
    @DisplayName("Submitting a rating score outside 1-5 returns 400")
    void invalidRatingValue() throws Exception {
        String customerToken = registerAndLogin("customer+badscore@saferide.test", "CUSTOMER",
                "+260970000045");
        String riderEmail = "rider+badscore@saferide.test";
        String riderToken = registerAndLogin(riderEmail, "RIDER", "+260970000046");
        approveAndPutOnline(riderEmail, "LIC-BADSCORE-001");

        String rideId = completeFullRide(customerToken, riderToken);

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/rate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"score":6,"review":"Score is out of range"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        org.hamcrest.Matchers.containsString("score")));
    }

    // ─── Helpers ────────────────────────────────────────────────────────

    private String registerAndLogin(String email, String role, String phone) throws Exception {
        registerUser(email, "Password1", "Test", "User", phone, role);
        return login(email, "Password1");
    }

    private String requestRide(String customerToken, String lat, String lng, String address) throws Exception {
        CreateRideRequest request = new CreateRideRequest();
        request.setPickupLatitude(new BigDecimal(lat));
        request.setPickupLongitude(new BigDecimal(lng));
        request.setPickupAddress(address);

        String response = mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode data = objectMapper.readTree(response).path("data");
        return data.path("id").asText();
    }

    private String completeFullRide(String customerToken, String riderToken) throws Exception {
        String rideId = requestRide(customerToken, "-15.41660000", "28.28710000", "Cairo Road, Lusaka");

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/accept")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/rides/" + rideId + "/start")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/rides/" + rideId + "/complete")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        return rideId;
    }

    private void approveAndPutOnline(String email, String licenseNumber) {
        User rider = userService.findEntityByEmail(email);
        RiderProfile profile = RiderProfile.builder()
                .user(rider)
                .licenseNumber(licenseNumber)
                .verificationStatus(RiderProfile.VerificationStatus.APPROVED)
                .online(true)
                .build();
        riderProfileRepository.save(profile);
    }
}
