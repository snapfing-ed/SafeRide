package com.saferide.backend.controller.v1;

import com.saferide.backend.dto.request.LoginRequest;
import com.saferide.backend.dto.request.RefreshTokenRequest;
import com.saferide.backend.dto.request.RegisterRequest;
import com.saferide.backend.dto.response.ApiResponse;
import com.saferide.backend.dto.response.AuthResponse;
import com.saferide.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication controller for SafeRide.
 *
 * All endpoints are public (configured in SecurityConfig).
 *
 * Base path: /api/v1/auth
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Register a new RIDER or CUSTOMER account.
     *
     * POST /api/v1/auth/register
     * Body: { fullName, email, password, phoneNumber, role }
     *
     * Returns 201 with access + refresh tokens on success.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        AuthResponse authResponse = authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful. Welcome to SafeRide!", authResponse));
    }

    /**
     * Authenticate with email + password.
     *
     * POST /api/v1/auth/login
     * Body: { email, password }
     *
     * Returns 200 with access + refresh tokens on success.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse authResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful.", authResponse));
    }

    /**
     * Exchange a valid refresh token for new access + refresh tokens.
     *
     * POST /api/v1/auth/refresh
     * Body: { refreshToken }
     *
     * Returns 200 with new token pair on success.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        AuthResponse authResponse = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully.", authResponse));
    }

    /**
     * Logout endpoint.
     *
     * POST /api/v1/auth/logout
     *
     * Since JWTs are stateless, logout is handled client-side (delete stored tokens).
     * This endpoint exists for future server-side token blacklisting support.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        // TODO: Week 3 – add refresh token blacklist / revocation table
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully. Please discard your tokens.", null));
    }
}