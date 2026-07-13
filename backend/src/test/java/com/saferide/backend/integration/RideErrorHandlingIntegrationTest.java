package com.saferide.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.saferide.backend.BaseIntegrationTest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Error handling, batch 1: ride-layer failures.
 */
@DisplayName("Error handling — ride")
class RideErrorHandlingIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("Cancelling someone else's ride returns 403")
    void cancelRideNotBelongingToUser() throws Exception {
        String ownerEmail = "owner+errhandling@saferide.test";
        String strangerEmail = "stranger+errhandling@saferide.test";
        String password = "Password1";

        registerUser(ownerEmail, password, "Ride", "Owner", "+260970000034", "CUSTOMER");
        registerUser(strangerEmail, password, "Random", "Stranger", "+260970000035", "CUSTOMER");

        String ownerToken = login(ownerEmail, password);
        String strangerToken = login(strangerEmail, password);

        CreateRideRequest request = new CreateRideRequest();
        request.setPickupLatitude(new BigDecimal("-15.41660000"));
        request.setPickupLongitude(new BigDecimal("28.28710000"));
        request.setPickupAddress("Cairo Road, Lusaka");

        String createResponse = mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode data = objectMapper.readTree(createResponse).path("data");
        String rideId = data.path("id").asText();

        String cancelBody = """
                {"reason":"I just felt like cancelling someone else's ride"}
                """;

        mockMvc.perform(post("/api/v1/rides/" + rideId + "/cancel")
                        .header("Authorization", "Bearer " + strangerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancelBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }
}
