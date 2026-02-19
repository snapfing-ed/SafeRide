package com.saferide.backend.service;

import com.saferide.backend.dto.request.LoginRequest;
import com.saferide.backend.dto.request.RefreshTokenRequest;
import com.saferide.backend.dto.request.RegisterRequest;
import com.saferide.backend.dto.response.AuthResponse;
import com.saferide.backend.exception.ResourceNotFoundException;
import com.saferide.backend.model.User;
import com.saferide.backend.repository.UserRepository;
import com.saferide.backend.security.jwt.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication service for SafeRide.
 *
 * Handles registration, login, and token refresh.
 * Admin users are created out-of-band (seeded) – public registration is for RIDER and CUSTOMER only.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    // Token expiry constants (seconds) – kept in sync with JwtProperties
    private static final long ACCESS_EXPIRY_SECONDS = 900L;      // 15 min
    private static final long REFRESH_EXPIRY_SECONDS = 604_800L; // 7 days

    // ─── Register ──────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Prevent admin self-registration
        if (request.getRole() == User.Role.ADMIN) {
            throw new IllegalArgumentException("Admin accounts cannot be created via public registration.");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        if (request.getPhoneNumber() != null
                && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("An account with this phone number already exists.");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .role(request.getRole())
                .active(true)
                .suspended(false)
                .build();

        userRepository.save(user);
        log.info("New {} registered: {}", user.getRole(), user.getEmail());

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        return buildAuthResponse(user, userDetails);
    }

    // ─── Login ─────────────────────────────────────────────────────────────

    public AuthResponse login(LoginRequest request) {
        // Delegate credential checking to Spring Security – throws on bad credentials
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().toLowerCase().trim(),
                        request.getPassword()
                )
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user, userDetails);
    }

    // ─── Refresh Token ─────────────────────────────────────────────────────

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        if (!jwtUtils.isTokenStructurallyValid(refreshToken)) {
            throw new IllegalArgumentException("Invalid or expired refresh token.");
        }

        if (!"refresh".equals(jwtUtils.extractTokenType(refreshToken))) {
            throw new IllegalArgumentException("Provided token is not a refresh token.");
        }

        String email = jwtUtils.extractUsername(refreshToken);
        UserDetails userDetails = userDetailsService.loadUserByUsername(email);

        if (!jwtUtils.isTokenValid(refreshToken, userDetails)) {
            throw new IllegalArgumentException("Refresh token has expired. Please log in again.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String newAccessToken = jwtUtils.generateAccessToken(userDetails);

        // Issue a new refresh token (rolling refresh – extends session on activity)
        String newRefreshToken = jwtUtils.generateRefreshToken(userDetails);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .accessTokenExpiresIn(ACCESS_EXPIRY_SECONDS)
                .refreshTokenExpiresIn(REFRESH_EXPIRY_SECONDS)
                .user(mapUserInfo(user))
                .build();
    }

    // ─── Helpers ───────────────────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user, UserDetails userDetails) {
        return AuthResponse.builder()
                .accessToken(jwtUtils.generateAccessToken(userDetails))
                .refreshToken(jwtUtils.generateRefreshToken(userDetails))
                .tokenType("Bearer")
                .accessTokenExpiresIn(ACCESS_EXPIRY_SECONDS)
                .refreshTokenExpiresIn(REFRESH_EXPIRY_SECONDS)
                .user(mapUserInfo(user))
                .build();
    }

    private AuthResponse.UserInfo mapUserInfo(User user) {
        return AuthResponse.UserInfo.builder()
                .id(user.getId().toString())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .active(user.isActive())
                .suspended(user.isSuspended())
                .build();
    }
}