package com.saferide.backend.config;

import com.saferide.backend.auth.security.jwt.JwtAuthenticationEntryPoint;
import com.saferide.backend.auth.security.jwt.JwtAuthenticationFilter;
import com.saferide.backend.auth.security.service.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security configuration for SafeRide.
 *
 * Secures all endpoints behind JWT authentication,
 * except public auth routes and health checks.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;
    private final JwtAuthenticationEntryPoint unauthorizedHandler;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimitFilter rateLimitFilter;
    private final SecurityHeadersFilter securityHeadersFilter;
    private final ApiKeyFilter apiKeyFilter;

    // ─── Public endpoints (no token required) ──────────────────────────────
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/**",
            "/api/v1/health/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/ws/**"   // WebSocket handshake — real auth happens at STOMP CONNECT
                       // via WebSocketAuthInterceptor, not the HTTP layer
    };

    // ─── Beans ─────────────────────────────────────────────────────────────

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt with strength 12 – good balance of security and performance
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Allow Android app, web admin dashboard, and local development
        configuration.setAllowedOriginPatterns(List.of(
                "http://localhost:*",
                "https://*.saferide.app",   // production web dashboard
                "capacitor://localhost",     // if using Capacitor wrapper
                "ionic://localhost"
        ));

        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Requested-With",
                "Accept",
                "X-Device-Id"         // SafeRide custom header for device tracking
        ));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L); // cache preflight for 1 hour

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // Disable CSRF – we use stateless JWT, so CSRF tokens are not needed
                .csrf(AbstractHttpConfigurer::disable)

                // Apply CORS configuration
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Return 401 for unauthenticated requests (no redirect to login page)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(unauthorizedHandler))

                // Stateless session – no HttpSession will be created or used
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Route authorization rules
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/rider/**").hasAnyRole("RIDER", "ADMIN")
                        .requestMatchers("/api/v1/customer/**").hasAnyRole("CUSTOMER", "ADMIN")
                        .anyRequest().authenticated()
                )

                // Wire in the custom UserDetailsService + BCrypt
                .authenticationProvider(authenticationProvider())

                // ─── Custom filter chain ────────────────────────────────────
                // Spring Security only knows a custom filter's position AFTER
                // it has been anchored to something — anchoring to a not-yet-
                // anchored custom class throws "does not have a registered
                // order". So this chain is built from the one known Spring
                // Security anchor (UsernamePasswordAuthenticationFilter)
                // outward, each new filter anchored to the previous custom
                // filter once IT is registered. Do not reorder these without
                // keeping that constraint in mind.
                //
                // Resulting runtime order:
                //   SecurityHeadersFilter -> ApiKeyFilter -> RateLimitFilter
                //   -> JwtAuthenticationFilter -> UsernamePasswordAuthenticationFilter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitFilter, JwtAuthenticationFilter.class)
                .addFilterBefore(apiKeyFilter, RateLimitFilter.class)
                .addFilterBefore(securityHeadersFilter, ApiKeyFilter.class);

        return http.build();
    }
}
