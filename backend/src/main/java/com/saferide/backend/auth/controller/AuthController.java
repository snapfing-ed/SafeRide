package com.saferide.backend.auth.controller;

import com.saferide.backend.auth.dto.AuthResponse;
import com.saferide.backend.auth.dto.LoginRequest;
import com.saferide.backend.auth.dto.GoogleLoginRequest;
import com.saferide.backend.auth.dto.RefreshTokenRequest;
import com.saferide.backend.auth.dto.RegisterRequest;
import com.saferide.backend.auth.service.AuthService;
import com.saferide.backend.shared.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE = "saferide_refresh";

    private final AuthService authService;

    @Value("${app.auth.cookie.secure:true}")
    private boolean cookieSecure;

    @Value("${app.auth.cookie.same-site:Lax}")
    private String cookieSameSite;

    private ResponseCookie buildRefreshCookie(String token, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_COOKIE, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/api/v1/auth")
                .maxAge(Math.max(0, maxAgeSeconds))
                .build();
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        AuthResponse authResponse = authService.register(request);
        ResponseCookie cookie = buildRefreshCookie(
                authResponse.getRefreshToken(),
                authResponse.getRefreshTokenExpiresIn()
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(authResponse, "Registration successful. Welcome to SafeRide!"));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse authResponse = authService.login(request);
        ResponseCookie cookie = buildRefreshCookie(
                authResponse.getRefreshToken(),
                authResponse.getRefreshTokenExpiresIn()
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(authResponse, "Login successful."));
    }

    @PostMapping("/google")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request
    ) {
        AuthResponse authResponse = authService.loginWithGoogle(request.getCredential(), request.getRole());
        ResponseCookie cookie = buildRefreshCookie(
                authResponse.getRefreshToken(), authResponse.getRefreshTokenExpiresIn());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(authResponse, "Google sign-in successful."));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookieRefreshToken,
            @RequestBody(required = false) RefreshTokenRequest request
    ) {
        String token = (cookieRefreshToken != null && !cookieRefreshToken.isBlank())
                ? cookieRefreshToken
                : (request != null ? request.getRefreshToken() : null);

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Refresh token is required.");
        }

        RefreshTokenRequest effectiveRequest = new RefreshTokenRequest();
        effectiveRequest.setRefreshToken(token);

        AuthResponse authResponse = authService.refreshToken(effectiveRequest);
        ResponseCookie cookie = buildRefreshCookie(
                authResponse.getRefreshToken(),
                authResponse.getRefreshTokenExpiresIn()
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(authResponse, "Token refreshed successfully."));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        ResponseCookie cleared = buildRefreshCookie("", 0);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .body(ApiResponse.success(null, "Logged out successfully."));
    }
}
