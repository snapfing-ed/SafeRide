package com.saferide.backend.auth.dto;

import com.saferide.backend.user.model.User;
import lombok.Builder;
import lombok.Data;

/**
 * Response body for successful authentication operations.
 *
 * The Android apps store the accessToken and use it in every subsequent request.
 * The refreshToken is stored securely and used only to get a new access token.
 */
@Data
@Builder
public class AuthResponse {

    private String accessToken;
    private String refreshToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private long accessTokenExpiresIn;   // seconds until access token expires
    private long refreshTokenExpiresIn;  // seconds until refresh token expires

    // Basic user info (so the app doesn't need a separate /me call on login)
    private UserInfo user;

    @Data
    @Builder
    public static class UserInfo {
        private String id;
        private String email;
        private String fullName;
        private User.Role role;
        private boolean active;
        private boolean suspended;
    }
}