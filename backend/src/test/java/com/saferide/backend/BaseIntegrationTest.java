package com.saferide.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for the real-Postgres integration suite (Week 8 Day 3).
 *
 * Deliberately NOT using @Testcontainers + @Container here — that lifecycle
 * starts/stops a container per test class, which is wasteful and slow
 * across ~15+ integration test classes. Instead this uses the documented
 * Testcontainers "singleton container" pattern: one container, started once
 * in a static initializer, shared across every subclass in the JVM, and
 * left running until the JVM exits (Testcontainers' Ryuk reaper cleans it
 * up automatically — no manual stop() needed or wanted).
 *
 * rate-limit.enabled and api-key.enabled are both false in
 * application-integration-test.yml, so most subclasses don't need to think
 * about either filter. The one test class that specifically tests rate
 * limiting or the API key filter should override those two properties back
 * to true via its own @DynamicPropertySource — see that test class for the
 * pattern once it exists.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
public abstract class BaseIntegrationTest {

    static final PostgreSQLContainer<?> postgres;

    static {
        postgres = new PostgreSQLContainer<>("postgres:16")
                .withDatabaseName("saferide_integration_test")
                .withUsername("test")
                .withPassword("test");
        postgres.start();
    }

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        // Same as prod/staging: Flyway owns the schema, Hibernate only
        // validates it matches the entities. NOT create-drop — this is the
        // whole point of using real Postgres instead of H2.
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;
}
