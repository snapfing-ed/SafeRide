package com.saferide.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.saferide.backend.BaseIntegrationTest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Concurrency scenario 2 of 3.
 *
 * Proves the rider-side guard added alongside this test: a rider who
 * already has an ACCEPTED/IN_PROGRESS ride is rejected when trying to
 * accept a second, unrelated REQUESTED ride from a different customer.
 * Mirrors the existing customer-side check in requestRide().
 */
@DisplayName("Ride concurrency — rider cannot accept a second active ride")
class RiderAlreadyHasActiveRideIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private RiderProfileRepository riderProfileRepository;

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("Rider with an ACCEPTED ride is blocked from accepting a second ride")
    void riderAlreadyHasActiveRide() throws Exception {
        String customer1Email = "customer1+busyrider@saferide.test";
        String customer2Email = "customer2+busyrider@saferide.test";
        String riderEmail = "rider+busy@saferide.test";
        String password = "Password1";

        registerUser(customer1Email, password, "Busy", "CustomerOne", "+260970000010", "CUSTOMER");
        registerUser(customer2Email, password, "Busy", "CustomerTwo", "+260970000011", "CUSTOMER");
        registerUser(riderEmail, password, "Busy", "Rider", "+260970000012", "RIDER");

        String customer1Token = login(customer1Email, password);
        String customer2Token = login(customer2Email, password);
        String riderToken = login(riderEmail, password);

        approveAndPutOnline(riderEmail, "LIC-BUSY-001");

        // ─── First ride: rider accepts it normally ─────────────────────────
        UUID firstRideId = requestRide(customer1Token, "-15.41660000", "28.28710000", "Cairo Road, Lusaka");

        mockMvc.perform(post("/api/v1/rides/" + firstRideId + "/accept")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isOk());

        Ride firstRide = rideRepository.findById(firstRideId).orElseThrow();
        assertThat(firstRide.getStatus()).isEqualTo(Ride.RideStatus.ACCEPTED);

        // ─── Second ride: different customer, same rider tries to accept ──
        UUID secondRideId = requestRide(customer2Token, "-15.40660000", "28.29710000", "Great East Road, Lusaka");

        mockMvc.perform(post("/api/v1/rides/" + secondRideId + "/accept")
                        .header("Authorization", "Bearer " + riderToken))
                .andExpect(status().isBadRequest());

        // ─── Repository is the source of truth ─────────────────────────────
        Ride secondRide = rideRepository.findById(secondRideId).orElseThrow();
        assertThat(secondRide.getStatus()).isEqualTo(Ride.RideStatus.REQUESTED);
        assertThat(secondRide.getRider()).isNull();

        // First ride is untouched by the failed second attempt
        Ride firstRideAfter = rideRepository.findById(firstRideId).orElseThrow();
        assertThat(firstRideAfter.getStatus()).isEqualTo(Ride.RideStatus.ACCEPTED);
    }

    // ─── Helpers ────────────────────────────────────────────────────────

    private UUID requestRide(String customerToken, String lat, String lng, String address) throws Exception {
        CreateRideRequest rideRequest = new CreateRideRequest();
        rideRequest.setPickupLatitude(new BigDecimal(lat));
        rideRequest.setPickupLongitude(new BigDecimal(lng));
        rideRequest.setPickupAddress(address);

        String response = mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rideRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode data = objectMapper.readTree(response).path("data");
        return UUID.fromString(data.path("id").asText());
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
