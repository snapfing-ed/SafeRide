package com.saferide.backend.auth.service;

import com.saferide.backend.auth.dto.LoginRequest;
import com.saferide.backend.auth.dto.RefreshTokenRequest;
import com.saferide.backend.auth.dto.RegisterRequest;
import com.saferide.backend.auth.dto.AuthResponse;
import com.saferide.backend.config.JwtProperties;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.user.repository.UserRepository;
import com.saferide.backend.auth.security.jwt.JwtUtils;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;
    private final JwtProperties jwtProperties;
    private final GoogleIdentityService googleIdentityService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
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
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .role(request.getRole())
                .active(true)
                .suspended(false)
                .build();
        userRepository.save(user);
        if (user.getRole() == User.Role.RIDER) {
            RiderProfile profile = RiderProfile.builder()
                    .user(user)
                    .licenseNumber(null)
                    .verificationStatus(RiderProfile.VerificationStatus.BASIC_PENDING)
                    .build();
            riderProfileRepository.save(profile);
        }
        log.info("New {} registered: {}", user.getRole(), user.getEmail());
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        return buildAuthResponse(user, userDetails);
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().toLowerCase().trim(),
                        request.getPassword()
                )
        );
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User", userDetails.getUsername()));
        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user, userDetails);
    }

    @Transactional
    public AuthResponse loginWithGoogle(String credential, User.Role requestedRole) {
        User user = googleIdentityService.resolveUser(credential, requestedRole);
        if (!user.isActive() || user.isSuspended()) {
            throw new IllegalArgumentException("This account is not currently allowed to sign in.");
        }
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        return buildAuthResponse(user, userDetails);
    }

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
                .orElseThrow(() -> new ResourceNotFoundException("User", email));
        return AuthResponse.builder()
                .accessToken(jwtUtils.generateAccessToken(userDetails))
                .refreshToken(jwtUtils.generateRefreshToken(userDetails))
                .tokenType("Bearer")
                .accessTokenExpiresIn(jwtProperties.getAccessTokenExpiryMs() / 1000)
                .refreshTokenExpiresIn(jwtProperties.getRefreshTokenExpiryMs() / 1000)
                .user(mapUserInfo(user))
                .build();
    }

    private AuthResponse buildAuthResponse(User user, UserDetails userDetails) {
        return AuthResponse.builder()
                .accessToken(jwtUtils.generateAccessToken(userDetails))
                .refreshToken(jwtUtils.generateRefreshToken(userDetails))
                .tokenType("Bearer")
                .accessTokenExpiresIn(jwtProperties.getAccessTokenExpiryMs() / 1000)
                .refreshTokenExpiresIn(jwtProperties.getRefreshTokenExpiryMs() / 1000)
                .user(mapUserInfo(user))
                .build();
    }

    private AuthResponse.UserInfo mapUserInfo(User user) {
        return AuthResponse.UserInfo.builder()
                .id(user.getId().toString())
                .email(user.getEmail())
                .fullName(user.getFirstName() + " " + user.getLastName())
                .role(user.getRole())
                .active(user.isActive())
                .suspended(user.isSuspended())
                .build();
    }
}
