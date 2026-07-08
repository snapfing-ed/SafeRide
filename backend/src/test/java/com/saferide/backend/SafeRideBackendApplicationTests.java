package com.saferide.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SafeRideBackendApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the Spring context starts successfully.
        // Uses H2 in-memory DB (see src/test/resources/application-test.yml)
        // so PostgreSQL does NOT need to be running for this test to pass.
    }
}
