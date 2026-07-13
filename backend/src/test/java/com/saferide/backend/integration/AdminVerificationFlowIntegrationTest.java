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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Admin verification flow — pending queue, approve, reject, statistics")
class AdminVerificationFlowIntegrationTest extends BaseIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired RiderProfileRepository riderProfileRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Admin sees pending riders, approves one, rejects another with a reason")
    void adminVerificationFlow() throws Exception {

        User admin = User.builder()
                .email("admin+verifyflow@saferide.test")
                .passwordHash(passwordEncoder.encode("AdminPass123!"))
                .firstName("Admin").lastName("User")
                .role(User.Role.ADMIN).active(true).suspended(false)
                .build();
        userRepository.save(admin);
        String adminToken = login("admin+verifyflow@saferide.test", "AdminPass123!");

        // ─── Two riders, both submit profiles, both start PENDING ──
        String approveEmail = "rider+toapprove@saferide.test";
        registerUser(approveEmail, "RiderPass123!", "To", "Approve", "+260955555555", "RIDER");
        String approveToken = login(approveEmail, "RiderPass123!");
        mockMvc.perform(post("/api/v1/rider/register")
                        .header("Authorization", "Bearer " + approveToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licenseNumber\":\"LIC-APPROVE-001\"}"))
                .andExpect(status().isCreated());

        String rejectEmail = "rider+toreject@saferide.test";
        registerUser(rejectEmail, "RiderPass123!", "To", "Reject", "+260966666666", "RIDER");
        String rejectToken = login(rejectEmail, "RiderPass123!");
        mockMvc.perform(post("/api/v1/rider/register")
                        .header("Authorization", "Bearer " + rejectToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licenseNumber\":\"LIC-REJECT-001\"}"))
                .andExpect(status().isCreated());

        RiderProfile toApprove = riderProfileRepository
                .findByUserId(userRepository.findByEmail(approveEmail).orElseThrow().getId())
                .orElseThrow();
        RiderProfile toReject = riderProfileRepository
                .findByUserId(userRepository.findByEmail(rejectEmail).orElseThrow().getId())
                .orElseThrow();

        // ─── Admin's pending queue should contain both ──────────────
        mockMvc.perform(get("/api/v1/admin/riders/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.riderId == '" + toApprove.getId() + "')]").exists())
                .andExpect(jsonPath("$.data.content[?(@.riderId == '" + toReject.getId() + "')]").exists());

        // ─── Approve one ─────────────────────────────────────────
        mockMvc.perform(post("/api/v1/admin/riders/" + toApprove.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // ─── Reject the other, with a reason ────────────────────
        mockMvc.perform(post("/api/v1/admin/riders/" + toReject.getId() + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Blurry license photo\"}"))
                .andExpect(status().isOk());

        // ─── Verify via repository — the source of truth, not the
        // response body, same pattern as riderFullJourney's rating check
        RiderProfile approvedProfile = riderProfileRepository.findById(toApprove.getId()).orElseThrow();
        assertThat(approvedProfile.getVerificationStatus())
                .isEqualTo(RiderProfile.VerificationStatus.APPROVED);

        RiderProfile rejectedProfile = riderProfileRepository.findById(toReject.getId()).orElseThrow();
        assertThat(rejectedProfile.getVerificationStatus())
                .isEqualTo(RiderProfile.VerificationStatus.REJECTED);
        assertThat(rejectedProfile.getRejectionReason()).isEqualTo("Blurry license photo");

        // ─── Statistics — deterministic given this test's exact state:
        // 2 riders registered (toApprove + toReject), 1 approved, 1 rejected
        // (so 0 pending), 0 customers registered in this test, 0 online
        // (neither rider called /rider/online).
        mockMvc.perform(get("/api/v1/admin/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRiders").value(2))
                .andExpect(jsonPath("$.data.totalCustomers").value(0))
                .andExpect(jsonPath("$.data.pendingVerification").value(0))
                .andExpect(jsonPath("$.data.approvedRiders").value(1))
                .andExpect(jsonPath("$.data.onlineRiders").value(0));
    }
}
