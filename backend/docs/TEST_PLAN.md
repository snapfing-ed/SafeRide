# Integration Test Plan – SafeRide Week 8 Day 3

## Test Infrastructure
- Framework: JUnit 5 + Spring Boot Test (@SpringBootTest)
- Database: Testcontainers PostgreSQL (real Postgres, not H2)
- HTTP Client: MockMvc for speed; TestRestTemplate for a few key
  full-servlet-stack flows
- Auth: helper methods to obtain JWT tokens for test users
- Cleanup: fresh container per test class, or transaction rollback

## A. Complete User Journeys (Happy Paths)
- riderFullJourney — register, verify, go online, complete ride, get rated
- customerFullJourney — register, request ride, track, rate rider
- adminVerificationFlow — pending riders, approve/reject, statistics

## B. Concurrent Ride Scenarios
- twoRidersAcceptSameRide — exactly one accept succeeds
- riderAlreadyHasActiveRide — can't accept a second ride
- customerAlreadyHasActiveRide — can't request a second ride

## C. Error Handling & Edge Cases
- registerDuplicateEmail
- loginInvalidCredentials
- accessProtectedEndpointWithoutToken
- riderGoOnlineWhileUnverified
- cancelRideNotBelongingToUser
- rateRideNotCompleted
- rateRideByNonParticipant
- invalidRatingValue
- locationUpdateWithoutActiveRide
- nearbyRiderSearch
- rateLimitExceeded — NOTE: /health also requires X-Api-Key header;
  include it or the request 401s before hitting the rate limiter.

## Implementation order
Happy paths -> concurrency (ExecutorService, parallel calls) -> error cases.

## Testcontainers setup
testImplementation 'org.springframework.boot:spring-boot-testcontainers'
testImplementation 'org.testcontainers:postgresql'

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
abstract class BaseIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
    }
}

## Bash/curl scripts
Stay as-is for exploratory testing and post-deploy smoke tests.
CI runs ./gradlew test, which includes the integration suite above.
