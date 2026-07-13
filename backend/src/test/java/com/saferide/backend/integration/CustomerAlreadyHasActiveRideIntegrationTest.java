package com.saferide.backend.integration;

import com.saferide.backend.BaseIntegrationTest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Concurrency scenario 3 of 3.
 *
 * Proves the existing customer-side guard in requestRide()
 * (existsByCustomerIdAndStatusIn) — unlike riderAlreadyHasActiveRide,
 * no fix was needed here, this protection already existed.
 */
@DisplayName("Ride concurrency — customer cannot request a second active ride")
class CustomerAlreadyHasActiveRideIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private RideRepository rideRepository;

    @Test
    @DisplayName("Customer with a REQUESTED ride is blocked from requesting a second ride")
    void customerAlreadyHasActiveRide() throws Exception {
        String customerEmail = "customer+doublebook@saferide.test";
        String password = "Password1";

        registerUser(customerEmail, password, "Double", "Booker", "+260970000020", "CUSTOMER");
        String customerToken = login(customerEmail, password);

        // ─── First request succeeds ─────────────────────────────────────
        CreateRideRequest firstRequest = buildRequest("-15.41660000", "28.28710000", "Cairo Road, Lusaka");

        String firstResponse = mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String firstRideId = objectMapper.readTree(firstResponse).path("data").path("id").asText();

        // ─── Second request from the same customer is blocked ──────────
        CreateRideRequest secondRequest = buildRequest("-15.40660000", "28.29710000", "Great East Road, Lusaka");

        mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(secondRequest)))
                .andExpect(status().isBadRequest());

        // ─── Repository confirms only one ride exists for this customer ─
        List<Ride> activeRides = rideRepository.findActiveRidesForUser(
                java.util.UUID.fromString(
                        objectMapper.readTree(firstResponse).path("data").path("customerId").asText()),
                List.of(Ride.RideStatus.REQUESTED, Ride.RideStatus.ACCEPTED, Ride.RideStatus.IN_PROGRESS)
        );

        assertThat(activeRides).hasSize(1);
        assertThat(activeRides.get(0).getId().toString()).isEqualTo(firstRideId);
    }

    private CreateRideRequest buildRequest(String lat, String lng, String address) {
        CreateRideRequest request = new CreateRideRequest();
        request.setPickupLatitude(new BigDecimal(lat));
        request.setPickupLongitude(new BigDecimal(lng));
        request.setPickupAddress(address);
        return request;
    }
}
