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
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Ride concurrency — race conditions under parallel load")
class RideConcurrencyIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private RiderProfileRepository riderProfileRepository;

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("Two riders accept the same ride simultaneously — exactly one wins")
    void twoRidersAcceptSameRide() throws Exception {
        String customerEmail = "customer+race@saferide.test";
        String rider1Email = "rider1+race@saferide.test";
        String rider2Email = "rider2+race@saferide.test";
        String password = "Password1";

        registerUser(customerEmail, password, "Race", "Customer", "+260970000001", "CUSTOMER");
        registerUser(rider1Email, password, "Race", "RiderOne", "+260970000002", "RIDER");
        registerUser(rider2Email, password, "Race", "RiderTwo", "+260970000003", "RIDER");

        String customerToken = login(customerEmail, password);
        String rider1Token = login(rider1Email, password);
        String rider2Token = login(rider2Email, password);

        approveAndPutOnline(rider1Email, "LIC-RACE-001");
        approveAndPutOnline(rider2Email, "LIC-RACE-002");

        CreateRideRequest rideRequest = new CreateRideRequest();
        rideRequest.setPickupLatitude(new BigDecimal("-15.41660000"));
        rideRequest.setPickupLongitude(new BigDecimal("28.28710000"));
        rideRequest.setPickupAddress("Cairo Road, Lusaka");

        String requestBody = objectMapper.writeValueAsString(rideRequest);

        String createResponse = mockMvc.perform(post("/api/v1/rides/request")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode createdRide = objectMapper.readTree(createResponse).path("data");
        UUID rideId = UUID.fromString(createdRide.path("id").asText());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        Callable<Integer> rider1Attempt = acceptTask(rideId, rider1Token, readyLatch, startLatch);
        Callable<Integer> rider2Attempt = acceptTask(rideId, rider2Token, readyLatch, startLatch);

        Future<Integer> future1 = pool.submit(rider1Attempt);
        Future<Integer> future2 = pool.submit(rider2Attempt);

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown();

        int status1 = future1.get(10, TimeUnit.SECONDS);
        int status2 = future2.get(10, TimeUnit.SECONDS);

        pool.shutdown();

        List<Integer> statuses = List.of(status1, status2);
        assertThat(statuses).containsExactlyInAnyOrder(200, 400);

        Ride finalRide = rideRepository.findById(rideId).orElseThrow();
        assertThat(finalRide.getStatus()).isEqualTo(Ride.RideStatus.ACCEPTED);
        assertThat(finalRide.getRider()).isNotNull();

        UUID rider1Id = userService.findEntityByEmail(rider1Email).getId();
        UUID rider2Id = userService.findEntityByEmail(rider2Email).getId();
        assertThat(finalRide.getRider().getId()).isIn(rider1Id, rider2Id);
    }

    private Callable<Integer> acceptTask(UUID rideId, String token,
                                          CountDownLatch readyLatch, CountDownLatch startLatch) {
        return () -> {
            readyLatch.countDown();
            startLatch.await(5, TimeUnit.SECONDS);
            return mockMvc.perform(post("/api/v1/rides/" + rideId + "/accept")
                            .header("Authorization", "Bearer " + token))
                    .andReturn().getResponse().getStatus();
        };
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
