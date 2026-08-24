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

## Week 15 Day 1 — Push Notifications (pending backend wiring)
- [ ] curl: register FCM token via PUT /api/v1/users/me/fcm-token
- [ ] curl: trigger ride request, confirm push fires to targeted/nearby riders
- [ ] Device: cold-start tap-to-navigate
- [ ] Device: background tap-to-navigate
- [ ] Device: foreground in-app notification display

## Week 15 Day 1 — Push Notifications
- [x] curl: register FCM token via PUT /api/v1/users/me/fcm-token (2026-08-14)
- [ ] curl: trigger ride request, confirm push fires to targeted/nearby riders
- [ ] Device: cold-start tap-to-navigate
- [ ] Device: background tap-to-navigate
- [ ] Device: foreground in-app notification display

## Week 15 Day 1 — Push Notifications
- [x] curl: register FCM token via PUT /api/v1/users/me/fcm-token (2026-08-14)
- [x] curl: trigger ride request, confirm push fires to nearby riders (2026-08-14) — graceful failure on fake token confirmed, ride flow unaffected
- [ ] curl: trigger targeted ride request (notifyTargetedRider path)
- [ ] curl: accept/complete ride, confirm customer push fires
- [ ] Device: cold-start tap-to-navigate
- [ ] Device: background tap-to-navigate
- [ ] Device: foreground in-app notification display

## Week 15 Day 1 — Push Notifications: paused, resume from Firebase Console isolation test
