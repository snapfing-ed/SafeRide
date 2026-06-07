package com.saferide.backend.auth.service;

import org.mockito.Spy;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.doReturn;

import com.saferide.backend.auth.dto.LoginRequest;
import com.saferide.backend.auth.dto.RegisterRequest;
import com.saferide.backend.auth.dto.AuthResponse;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import com.saferide.backend.auth.security.jwt.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtUtils jwtUtils;
    @Mock UserDetailsService userDetailsService;

    @InjectMocks AuthService authService;

    @Spy
    private User testRider;
    private UserDetails testUserDetails;

    @BeforeEach
    void setUp() {
        testRider = spy(User.builder()
                .email("rider@test.com")
                .passwordHash("hashed_password")
                .fullName("Test Rider")
                .role(User.Role.RIDER)
                .active(true)
                .suspended(false)
                .build());

        // Stub getId() to return a non-null UUID
        doReturn(UUID.randomUUID()).when(testRider).getId();

        // Sanity check – this will not throw NPE now
        assertThat(testRider.getId()).isNotNull();

        testUserDetails = org.springframework.security.core.userdetails.User.builder()
                .username("rider@test.com")
                .password("hashed_password")
                .authorities(List.of())
                .build();
    }


    // ─── Registration ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Register: success returns tokens and user info")
    void register_success() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test Rider");
        request.setEmail("rider@test.com");
        request.setPassword("Password1");
        request.setRole(User.Role.RIDER);

        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_password");

        // Simulate the DB assigning an ID when save() is called
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            // Use reflection to set the inherited id field
            try {
                java.lang.reflect.Field idField = user.getClass().getSuperclass().getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(user, UUID.randomUUID());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return user;
        });

        when(userDetailsService.loadUserByUsername(anyString())).thenReturn(testUserDetails);
        when(jwtUtils.generateAccessToken(any())).thenReturn("access_token");
        when(jwtUtils.generateRefreshToken(any())).thenReturn("refresh_token");

        AuthResponse response = authService.register(request);

        assertThat(response.getAccessToken()).isEqualTo("access_token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh_token");
        assertThat(response.getUser().getRole()).isEqualTo(User.Role.RIDER);
    }

    @Test
    @DisplayName("Register: duplicate email throws IllegalArgumentException")
    void register_duplicateEmail_throws() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("existing@test.com");
        request.setRole(User.Role.CUSTOMER);
        when(userRepository.existsByEmail("existing@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email already exists");
    }

    @Test
    @DisplayName("Register: ADMIN role is rejected")
    void register_adminRole_throws() {
        RegisterRequest request = new RegisterRequest();
        request.setRole(User.Role.ADMIN);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Admin accounts cannot be created");
    }

    // ─── Login ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Login: valid credentials return tokens")
    void login_success() {
        LoginRequest request = new LoginRequest();
        request.setEmail("rider@test.com");
        request.setPassword("Password1");

        var authToken = new UsernamePasswordAuthenticationToken(testUserDetails, null, List.of());
        when(authenticationManager.authenticate(any())).thenReturn(authToken);
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testRider));
        when(jwtUtils.generateAccessToken(any())).thenReturn("access_token");
        when(jwtUtils.generateRefreshToken(any())).thenReturn("refresh_token");

        AuthResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getUser().getEmail()).isEqualTo("rider@test.com");
    }

    @Test
    @DisplayName("Login: bad credentials propagate exception from AuthenticationManager")
    void login_badCredentials_throws() {
        LoginRequest request = new LoginRequest();
        request.setEmail("rider@test.com");
        request.setPassword("wrongpassword");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }
}