package com.saferide.backend.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Deliberately NOT a @Component â€” see FilterBeanConfig for why.
 *
 * Tiered by path: auth endpoints are brute-force targets so they get a tight
 * budget; location/ride endpoints are legitimate high-frequency telemetry
 * (location pings alone are 1/3s = 20/min per online rider at the service
 * layer) so they get separate, more generous budgets. Each tier has its own
 * bucket per client key, so a rider hammering /location can't starve their
 * own /ride calls or vice versa.
 */
public class RateLimitFilter implements Filter {

    private record RateLimitTier(String pathPrefix, int capacity, Duration period) {}

    // Order matters â€” first matching prefix wins, so check most-specific first.
    private static final List<RateLimitTier> TIERS = List.of(
            new RateLimitTier("/api/v1/auth/", 5, Duration.ofMinutes(1)),
            new RateLimitTier("/api/v1/location/", 60, Duration.ofMinutes(1)),
            new RateLimitTier("/api/v1/ride/", 40, Duration.ofMinutes(1)),
            new RateLimitTier("/api/v1/rider/", 120, Duration.ofMinutes(1))
    );
    private static final RateLimitTier DEFAULT_TIER =
            new RateLimitTier("__default__", 20, Duration.ofMinutes(1));

    // Same caveat as before: unbounded map, fine for dev/staging. Before real
    // production traffic, swap for a Caffeine cache with expireAfterAccess.
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    // Toggle for integration tests â€” shared Spring context across test
    // classes means a shared bucket map, which blows through real limits
    // fast when many tests each call /auth/**. Default true everywhere;
    // only the integration-test profile sets this false, and the one
    // dedicated rate-limit test overrides it back to true for its own
    // isolated context.
    private final boolean enabled;

    public RateLimitFilter(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!enabled) {
            chain.doFilter(request, response);
            return;
        }
        HttpServletRequest httpRequest = (HttpServletRequest) request;

        // Admin dashboard and management endpoints are authenticated by
        // JWT + ROLE_ADMIN, so the IP-based rate limiter is not needed
        // here. Bypassing prevents the admin dashboard's multiple
        // simultaneous data-fetch calls from hitting the 20/min limit.
        if (httpRequest.getRequestURI().startsWith("/api/v1/admin") || httpRequest.getRequestURI().startsWith("/api/v1/health")) {
            chain.doFilter(request, response);
            return;
        }

        RateLimitTier tier = resolveTier(httpRequest.getRequestURI());
        String clientKey = resolveClientKey(httpRequest);
        String bucketKey = tier.pathPrefix() + "|" + clientKey;

        Bucket bucket = buckets.computeIfAbsent(bucketKey, k -> Bucket.builder()
                .addLimit(Bandwidth.classic(tier.capacity(), Refill.intervally(tier.capacity(), tier.period())))
                .build());

        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            httpResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            httpResponse.getWriter().write("{\"success\":false,\"error\":\"Too many requests\"}");
        }
    }

    private RateLimitTier resolveTier(String path) {
        for (RateLimitTier tier : TIERS) {
            if (path.startsWith(tier.pathPrefix())) {
                return tier;
            }
        }
        return DEFAULT_TIER;
    }

    /**
     * TODO before production: only trust X-Forwarded-For when the immediate
     * connection is from a known, trusted proxy (your load balancer's IP) â€”
     * otherwise any client can spoof this header and dodge rate limiting
     * entirely by claiming a fresh IP on every request.
     */
    private String resolveClientKey(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
