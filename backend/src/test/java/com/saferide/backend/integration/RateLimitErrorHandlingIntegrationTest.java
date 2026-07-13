package com.saferide.backend.integration;

import com.saferide.backend.BaseIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("Error handling — rate limiting")
class RateLimitErrorHandlingIntegrationTest extends BaseIntegrationTest {

    // Overrides the suite-wide default (false, set in
    // application-integration-test.yml so 15 other test classes sharing
    // a Spring context don't blow through real limits) back to true for
    // THIS class only. Different property value = different Spring
    // context cache key = a fresh context with its own RateLimitFilter
    // bean and its own empty bucket map, isolated from every other test.
    @DynamicPropertySource
    static void enableRateLimit(DynamicPropertyRegistry registry) {
        registry.add("saferide.security.rate-limit.enabled", () -> "true");
    }

    @Test
    @DisplayName("Exceeding the /auth tier's 5/min limit returns 429")
    void rateLimitExceeded() throws Exception {
        String body = """
                {"email":"nonexistent+ratelimit@saferide.test","password":"wrong"}
                """;

        int under401 = 0;
        int rateLimited429 = 0;

        // Auth tier is exactly 5/min (see RateLimitFilter.TIERS) — firing
        // 8 sequential requests guarantees crossing the threshold. Wrong
        // credentials against a nonexistent account -> 401 for the first
        // 5 (auth logic runs normally), then 429 once the bucket empties,
        // never reaching auth logic at all for the remaining 3.
        for (int i = 0; i < 8; i++) {
            int status = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andReturn().getResponse().getStatus();

            if (status == 429) {
                rateLimited429++;
            } else if (status == 401) {
                under401++;
            }
        }

        assertThat(under401).isEqualTo(5);
        assertThat(rateLimited429).isEqualTo(3);
    }
}
