package com.saferide.backend.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.util.List;

/**
 * Deliberately NOT a @Component — same double-registration reasoning as
 * RateLimitFilter/SecurityHeadersFilter. See FilterBeanConfig.
 *
 * Identifies the calling *app*, not the user — gates the endpoints that
 * have zero other protection because JWT doesn't apply to them by design
 * (auth + health are in SecurityConfig's PUBLIC_ENDPOINTS). One shared key
 * for now since only Android exists; revisit to per-platform keys if/when
 * iOS is added.
 */
public class ApiKeyFilter implements Filter {

    // Base paths, no trailing slash — matched via equals() or startsWith(base + "/")
    // below, NOT a bare startsWith(prefix) against a trailing-slash string.
    // A bare startsWith("/api/v1/health/") against the real request path
    // "/api/v1/health" (no trailing slash) evaluates false, which silently
    // let every request through unchecked — caught via curl testing, not
    // compilation.
    private static final List<String> PROTECTED_BASE_PATHS = List.of(
            "/api/v1/auth",
            "/api/v1/health"
    );

    private final String expectedApiKey;
    private final boolean enabled; // see RateLimitFilter for why this exists

    public ApiKeyFilter(String expectedApiKey, boolean enabled) {
        this.expectedApiKey = expectedApiKey;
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
        String path = httpRequest.getRequestURI();

        boolean requiresKey = PROTECTED_BASE_PATHS.stream()
                .anyMatch(base -> path.equals(base) || path.startsWith(base + "/"));
        if (!requiresKey) {
            chain.doFilter(request, response);
            return;
        }

        String providedKey = httpRequest.getHeader("X-Api-Key");
        if (providedKey == null || !constantTimeEquals(providedKey, expectedApiKey)) {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(HttpStatus.UNAUTHORIZED.value());
            httpResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            httpResponse.getWriter().write("{\"success\":false,\"error\":\"Missing or invalid API key\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    // Constant-time comparison — avoids leaking key correctness via response timing.
    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
