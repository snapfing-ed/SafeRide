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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Week 8 Day 3 — Error handling, batch 3: location-layer failures + search.
 *
 * Both tests here exercise fixes made in this same pass:
 *  - locationUpdateWithoutActiveRide proves the new ride-participant guard
 *    in LocationService.recordLocation()
 *  - nearbyRiderSearch proves the corrected Haversine query in
 *    RiderProfileRepository.findNearbyOnlineRiders() (previously hardcoded
 *    against (0,0) instead of the rider's actual last-known position)
 */
@DisplayName("Error handling — location")
class LocationErrorHandlingIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private RiderProfileRepository riderProfileRepository;

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("Posting a location ping tagged with a ride you're not part of returns 403")
    void locationUpdateWithoutActiveRide() throws Exception {
        String ownerToken = registerAndLogin("customer+locowner@saferide.test", "CUSTOMER",
                "+260970000050");
        String strangerToken = registerAndLogin("customer+locstranger@saferide.test", "CUSTOMER",
                "+260970000051");

        String rideId = requestRide(ownerToken, "-15.41660000", "28.28710000", "Cairo Road, Lusaka");

        String pingBody = """
                {"latitude":-15.4200,"longitude":28.2900,"accuracy":10,"rideId":"%s"}
                """.formatted(rideId);

        // strangerToken has no relationship to this ride at all.
        mockMvc.perform(post("/api/v1/location/update")
                        .header("Authorization", "Bearer " + strangerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pingBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"))
                .andExpect(jsonPath("$.error").value(
                        org.hamcrest.Matchers.containsString("not a participant")));
    }

    @Test
    @DisplayName("Nearby search returns only riders within radius, correctly distanced")
    void nearbyRiderSearch() throws Exception {
        String nearRiderEmail = "rider+near@saferide.test";
        String farRiderEmail = "rider+far@saferide.test";
        String customerToken = registerAndLogin("customer+nearby@saferide.test", "CUSTOMER",
                "+260970000052");
        registerAndLogin(nearRiderEmail, "RIDER", "+260970000053");
        registerAndLogin(farRiderEmail, "RIDER", "+260970000054");

        // Search point: Cairo Road, Lusaka (-15.4166, 28.2871)
        // Near rider: ~1km away, within a 5km radius search.
        approveOnlineAndLocate(nearRiderEmail, "LIC-NEAR-001",
                new BigDecimal("-15.4250"), new BigDecimal("28.2950"));
        // Far rider: Kitwe, ~330km from Lusaka — well outside any sane radiusKm.
        approveOnlineAndLocate(farRiderEmail, "LIC-FAR-001",
                new BigDecimal("-12.8024"), new BigDecimal("28.2132"));

        String response = mockMvc.perform(get("/api/v1/location/nearby-riders")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("lat", "-15.4166")
                        .param("lng", "28.2871")
                        .param("radiusKm", "5.0"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode results = objectMapper.readTree(response).path("data");

        assertThat(results.isArray()).isTrue();
        assertThat(results.size()).isEqualTo(1);
        assertThat(results.get(0).path("fullName").asText()).contains("Test User");
        assertThat(results.get(0).path("distanceKm").asDouble()).isLessThan(5.0);

        // Confirm the far rider genuinely isn't in the result set by name/id,
        // not just by count — guards against a coincidentally-right count.
        User farRider = userService.findEntityByEmail(farRiderEmail);
        for (JsonNode result : results) {
            assertThat(result.path("riderId").asText())
                    .isNotEqualTo(riderProfileRepository.findByUserId(farRider.getId())
                            .orElseThrow().getId().toString());
        }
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

        return objectMapper.readTree(response).path("data").path("id").asText();
    }

    private void approveOnlineAndLocate(String email, String licenseNumber,
                                         BigDecimal lat, BigDecimal lng) {
        User rider = userService.findEntityByEmail(email);
        RiderProfile profile = RiderProfile.builder()
                .user(rider)
                .licenseNumber(licenseNumber)
                .verificationStatus(RiderProfile.VerificationStatus.APPROVED)
                .online(true)
                .lastKnownLatitude(lat)
                .lastKnownLongitude(lng)
                .lastLocationUpdatedAt(java.time.Instant.now())
                .build();
        riderProfileRepository.save(profile);
    }
}
