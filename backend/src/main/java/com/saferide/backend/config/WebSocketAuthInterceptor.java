package com.saferide.backend.config;

import com.saferide.backend.auth.security.jwt.JwtUtils;
import com.saferide.backend.auth.security.service.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP CONNECT frames.
 *
 * The initial WebSocket HTTP handshake is intentionally public (see
 * SecurityConfig — "/ws/**" is permitted) because the JWT isn't available
 * as a standard Authorization header at handshake time on most STOMP
 * clients (including Flutter's stomp_dart_client). Instead, the client
 * sends the token as a STOMP header on the CONNECT frame itself:
 *
 *   CONNECT
 *   Authorization:Bearer eyJhbGc...
 *
 * This interceptor validates that token and attaches a Principal to the
 * STOMP session, so subsequent SEND/SUBSCRIBE frames on the same session
 * are authenticated without re-sending the token every message.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtUtils jwtUtils;
    private final UserDetailsServiceImpl userDetailsService;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("WebSocket CONNECT rejected: missing or malformed Authorization header");
                throw new org.springframework.messaging.MessagingException(
                        "Missing or malformed Authorization header on STOMP CONNECT");
            }

            String token = authHeader.substring(7);

            if (!jwtUtils.isTokenStructurallyValid(token)) {
                log.warn("WebSocket CONNECT rejected: invalid or expired token");
                throw new org.springframework.messaging.MessagingException(
                        "Invalid or expired token");
            }

            if (!"access".equals(jwtUtils.extractTokenType(token))) {
                log.warn("WebSocket CONNECT rejected: refresh token used instead of access token");
                throw new org.springframework.messaging.MessagingException(
                        "Refresh tokens cannot be used for WebSocket authentication");
            }

            String username = jwtUtils.extractUsername(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());

            accessor.setUser(authentication);
            log.debug("WebSocket authenticated: {}", username);
        }

        return message;
    }
}
