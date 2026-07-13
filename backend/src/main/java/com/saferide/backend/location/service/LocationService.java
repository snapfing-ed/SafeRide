package com.saferide.backend.location.service;

import com.saferide.backend.location.dto.LocationResponse;
import com.saferide.backend.location.dto.LocationUpdateRequest;
import com.saferide.backend.location.dto.NearbyRiderResponse;
import com.saferide.backend.location.model.LocationHistory;
import com.saferide.backend.location.repository.LocationHistoryRepository;
import com.saferide.backend.location.util.DistanceCalculator;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LocationService {

    private final LocationHistoryRepository locationHistoryRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final RideRepository rideRepository;
    private final UserService userService;
    private final SimpMessagingTemplate messagingTemplate;

    // ─── Configuration (candidates to externalize into application.yml
    //     as saferide.location.* properties in a later pass) ───────────
    private static final int MIN_UPDATE_INTERVAL_SECONDS = 3;
    private static final double MAX_ACCURACY_METERS = 100.0;

    /**
     * Record a location ping. Validates GPS accuracy, enforces a minimum
     * interval between updates per rider (cheap spam/battery-drain guard —
     * matches the timeline's "500ms API response" target by rejecting
     * cheaply rather than doing wasted DB writes), persists to the
     * append-only location_history table, and refreshes the rider's
     * denormalized last-known-position cache on rider_profiles so nearby
     * search stays fast.
     */
    @Transactional
    public LocationResponse recordLocation(UUID userId, LocationUpdateRequest request) {
        validateAccuracy(request.getAccuracy());
        enforceRateLimit(userId);
        if (request.getRideId() != null) {
            validateRideParticipant(userId, request.getRideId());
        }

        User user = userService.findById(userId);

        LocationHistory location = LocationHistory.builder()
                .rider(user)
                .rideId(request.getRideId())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .accuracy(request.getAccuracy())
                .recordedAt(Instant.now())
                .build();

        location = locationHistoryRepository.save(location);

        refreshRiderLocationCache(userId, request);

        LocationResponse response = LocationResponse.from(location);

        // Only broadcast when this ping is tied to an active ride — pings
        // outside a ride (e.g. a rider just idling online) have no
        // customer subscribed to hear about them.
        if (request.getRideId() != null) {
            messagingTemplate.convertAndSend(
                    "/topic/rides/" + request.getRideId() + "/location", response);
        }

        log.debug("Location recorded for user {} ({}, {})", userId,
                request.getLatitude(), request.getLongitude());

        return response;
    }

    /**
     * Accepts a batch of pings in one request — intended for mobile clients
     * flushing a queue built up while offline (Week 15: "Queue failed
     * requests, retry on reconnection"). Skips the rate-limit check between
     * items in the same batch (they're historical, not live spam), but each
     * item still gets accuracy-validated individually.
     */
    @Transactional
    public List<LocationResponse> recordLocationBatch(UUID userId, List<LocationUpdateRequest> requests) {
        User user = userService.findById(userId);

        List<LocationHistory> saved = requests.stream()
                .peek(req -> validateAccuracy(req.getAccuracy()))
                .peek(req -> {
                    if (req.getRideId() != null) {
                        validateRideParticipant(userId, req.getRideId());
                    }
                })
                .map(req -> LocationHistory.builder()
                        .rider(user)
                        .rideId(req.getRideId())
                        .latitude(req.getLatitude())
                        .longitude(req.getLongitude())
                        .accuracy(req.getAccuracy())
                        .recordedAt(Instant.now())
                        .build())
                .map(locationHistoryRepository::save)
                .toList();

        if (!requests.isEmpty()) {
            refreshRiderLocationCache(userId, requests.get(requests.size() - 1));
        }

        log.info("Batch of {} location(s) recorded for user {}", saved.size(), userId);
        return saved.stream().map(LocationResponse::from).toList();
    }

    /**
     * Find online, verified riders within radiusKm of a point, nearest
     * first. Delegates the actual filtering to a native Haversine query
     * (RiderProfileRepository.findNearbyOnlineRiders) and recomputes
     * distance in Java only for the response DTO's display value.
     */
    @Transactional(readOnly = true)
    public List<NearbyRiderResponse> findNearbyRiders(double lat, double lng, double radiusKm) {
        List<RiderProfile> nearby = riderProfileRepository.findNearbyOnlineRiders(lat, lng, radiusKm);

        return nearby.stream()
                .map(profile -> {
                    double distance = DistanceCalculator.haversineKm(
                            lat, lng,
                            profile.getLastKnownLatitude().doubleValue(),
                            profile.getLastKnownLongitude().doubleValue());
                    return NearbyRiderResponse.from(profile, distance);
                })
                .toList();
    }

    /**
     * Full route for a ride, chronological order. rideId is currently a
     * plain UUID (no Ride entity exists until Week 6) — this method works
     * today by querying location_history directly; no ride-existence check
     * is performed yet, since there's no Ride repository to check against.
     * TODO(Week 6): validate rideId exists and that the requesting user is
     * a participant (rider or customer) before returning the route.
     */
    @Transactional(readOnly = true)
    public List<LocationResponse> getRouteForRide(UUID rideId) {
        List<LocationHistory> route = locationHistoryRepository.findByRideIdOrderByRecordedAtAsc(rideId);
        return route.stream().map(LocationResponse::from).toList();
    }

    // ─── Internal Helpers ──────────────────────────────────────────────

    /**
     * Bug fix (Week 8 Day 3): previously any authenticated user could tag a
     * location ping with an arbitrary rideId — no check that the ride
     * existed, was active, or that the caller was actually a participant.
     * That meant fabricated GPS data could be broadcast onto any ride's
     * live-tracking topic just by guessing a UUID. Now requires the ride to
     * exist and the caller to be its customer or assigned rider.
     */
    private void validateRideParticipant(UUID userId, UUID rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId.toString()));

        boolean isParticipant = ride.getCustomer().getId().equals(userId)
                || (ride.getRider() != null && ride.getRider().getId().equals(userId));

        if (!isParticipant) {
            throw new AccessDeniedException("You are not a participant in this ride.");
        }
    }

    private void validateAccuracy(java.math.BigDecimal accuracy) {
        if (accuracy != null && accuracy.doubleValue() > MAX_ACCURACY_METERS) {
            throw new IllegalArgumentException(
                    "GPS accuracy too low (" + accuracy + "m). Must be within "
                            + MAX_ACCURACY_METERS + "m to be accepted.");
        }
    }

    private void enforceRateLimit(UUID userId) {
        locationHistoryRepository.findMostRecentForRider(userId).ifPresent(last -> {
            Duration sinceLast = Duration.between(last.getRecordedAt(), Instant.now());
            if (sinceLast.getSeconds() < MIN_UPDATE_INTERVAL_SECONDS) {
                throw new IllegalArgumentException(
                        "Location updates too frequent. Please wait at least "
                                + MIN_UPDATE_INTERVAL_SECONDS + " seconds between updates.");
            }
        });
    }

    /**
     * Only riders (users with a RiderProfile) get a location cache entry —
     * customers post locations too (for pickup point selection) but have
     * no RiderProfile to cache against, so this silently no-ops for them.
     */
    private void refreshRiderLocationCache(UUID userId, LocationUpdateRequest request) {
        riderProfileRepository.findByUserId(userId).ifPresent(profile -> {
            profile.setLastKnownLatitude(request.getLatitude());
            profile.setLastKnownLongitude(request.getLongitude());
            profile.setLastLocationUpdatedAt(Instant.now());
            riderProfileRepository.save(profile);
        });
    }
}
