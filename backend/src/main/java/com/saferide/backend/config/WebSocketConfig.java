package com.saferide.backend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP-over-WebSocket configuration.
 *
 * Broker topics (server to client broadcasts, read-only for clients):
 *   /topic/rides/{rideId}/location   - live rider position during a ride
 *   /topic/rides/{rideId}/status     - ride lifecycle changes (accepted, started, etc.)
 *   /topic/riders/{riderId}/requests - new ride requests pushed to a specific rider
 *
 * Uses Spring's simple in-memory broker - fine for single-instance dev.
 * If SafeRide ever runs multiple app instances behind a load balancer,
 * this needs to become a full external broker (RabbitMQ STOMP relay) so
 * broadcasts reach clients connected to a different instance. Flagged
 * here, not built now - same "revisit at multi-instance scale" pattern
 * as the Ride optimistic-locking deferral from Week 6.
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthInterceptor webSocketAuthInterceptor;

    /** Extra allowed web origins, comma-separated (env: SAFERIDE_CORS_ALLOWED_ORIGINS). */
    @Value("${saferide.cors.allowed-origins:}")
    private String extraAllowedOrigins;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // No SockJS fallback - Flutter's STOMP clients connect natively,
        // no need for the HTTP-polling fallback SockJS exists for (that's
        // a browser-compatibility feature we don't need for a mobile app).
        // Browser origins (admin dashboard) are restricted to the same list as CORS.
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(CorsOrigins.resolve(extraAllowedOrigins).toArray(new String[0]));
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketAuthInterceptor);
    }
}