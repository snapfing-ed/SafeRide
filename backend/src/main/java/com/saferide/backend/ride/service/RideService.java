package com.saferide.backend.ride.service;

import com.saferide.backend.location.util.DistanceCalculator;
import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.pricing.service.FareCalculationService;
import com.saferide.backend.ride.dto.CancelRideRequest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import com.saferide.backend.ride.dto.FareEstimateResponse;
import com.saferide.backend.ride.dto.NewRideRequestEvent;
import com.saferide.backend.ride.dto.RideResponse;
import com.saferide.backend.ride.dto.RiderDashboardStatsResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.service.UserService;
import com.saferide.backend.vehicle.model.Vehicle;
import com.saferide.backend.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RideService {

    private final RideRepository rideRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final UserService userService;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final FareCalculationService fareCalculationService;
    private final VehicleRepository vehicleRepository;

    private static final ZoneId RIDER_TIMEZONE = ZoneId.of("Africa/Lusaka");

    @Value("${saferide.ride.search-radius-km:5.0}")
    private double searchRadiusKm;

    @Value("${saferide.ride.request-timeout-seconds:45}")
    private long requestTimeoutSeconds;

    private static final List<Ride.RideStatus> ACTIVE_STATUSES = List.of(
            Ride.RideStatus.REQUESTED,
            Ride.RideStatus.ACCEPTED,
            Ride.RideStatus.IN_PROGRESS
    );

    // ─── Request ────────────────────────────────────────────────────────────

    @Transactional
    public RideResponse requestRide(UUID customerId, CreateRideRequest request) {
        User customer = userService.findById(customerId);

        if (rideRepository.existsByCustomerIdAndStatusIn(customerId, ACTIVE_STATUSES)) {
            throw new IllegalArgumentException(
                    "You already have an active ride. Complete or cancel it before requesting another.");
        }

        Ride ride = Ride.builder()
                .customer(customer)
                .status(Ride.RideStatus.REQUESTED)
                .pickupLatitude(request.getPickupLatitude())
                .pickupLongitude(request.getPickupLongitude())
                .pickupAddress(request.getPickupAddress())
                .dropoffLatitude(request.getDropoffLatitude())
                .dropoffLongitude(request.getDropoffLongitude())
                .dropoffAddress(request.getDropoffAddress())
                .build();

        ride = rideRepository.save(ride);
        log.info("Ride {} requested by customer {}", ride.getId(), customerId);

        if (request.getRiderId() != null) {
            notifyTargetedRider(ride, request.getRiderId());
        } else {
            notifyNearbyRiders(ride);
        }

        return RideResponse.from(ride);
    }

    private void notifyNearbyRiders(Ride ride) {
        List<RiderProfile> nearby = riderProfileRepository.findNearbyOnlineRiders(
                ride.getPickupLatitude().doubleValue(),
                ride.getPickupLongitude().doubleValue(),
                searchRadiusKm
        );

        if (nearby.isEmpty()) {
            log.warn("No online riders found within {}km for ride {}", searchRadiusKm, ride.getId());
            return;
        }

        NewRideRequestEvent event = NewRideRequestEvent.from(ride);

        for (RiderProfile profile : nearby) {
            notificationService.sendEmail(
                    profile.getUser().getEmail(),
                    "SafeRide: New ride request nearby",
                    "A customer near you has requested a ride. Open the app to view and accept it."
            );
            messagingTemplate.convertAndSend(
                    "/topic/riders/" + profile.getUser().getId() + "/requests", event);
            notificationService.sendPush(
                    profile.getUser().getFcmToken(),
                    "New ride request nearby",
                    "A customer near you has requested a ride.",
                    Map.of("type", "RIDE_REQUEST", "rideId", ride.getId().toString())
            );
        }
        log.info("Notified {} nearby riders for ride {} (email + WebSocket + push)", nearby.size(), ride.getId());
    }

    private void notifyTargetedRider(Ride ride, UUID riderId) {
        RiderProfile profile = riderProfileRepository.findByUserId(riderId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", riderId.toString()));

        if (!profile.isOnline() || profile.getVerificationStatus() != RiderProfile.VerificationStatus.APPROVED) {
            throw new IllegalArgumentException("That rider is no longer available. Please choose another.");
        }

        NewRideRequestEvent event = NewRideRequestEvent.from(ride);

        notificationService.sendEmail(
                profile.getUser().getEmail(),
                "SafeRide: New ride request",
                "A customer has requested you directly for a ride. Open the app to view and accept it."
        );
        messagingTemplate.convertAndSend(
                "/topic/riders/" + profile.getUser().getId() + "/requests", event);
        notificationService.sendPush(
                profile.getUser().getFcmToken(),
                "New ride request",
                "A customer has requested you directly for a ride.",
                Map.of("type", "RIDE_REQUEST", "rideId", ride.getId().toString())
        );

        log.info("Ride {} offered directly to rider {} (email + WebSocket + push)", ride.getId(), riderId);
    }

    // ─── Accept ─────────────────────────────────────────────────────────────

    @Transactional
    public RideResponse acceptRide(UUID rideId, UUID riderId) {
        if (rideRepository.existsByRiderIdAndStatusIn(riderId, ACTIVE_STATUSES)) {
            throw new IllegalArgumentException(
                    "You already have an active ride. Complete or cancel it before accepting another.");
        }

        int updated = rideRepository.acceptRideIfAvailable(rideId, riderId);

        if (updated == 0) {
            Ride ride = findByIdOrThrow(rideId);
            throw new IllegalArgumentException(
                    "This ride is no longer available. Current status: " + ride.getStatus());
        }

        Ride ride = findByIdOrThrow(rideId);
        log.info("Ride {} accepted by rider {}", rideId, riderId);
        broadcastStatus(ride);
        notifyCustomerPush(ride, "Rider on the way", "Your rider has accepted and is on the way.");
        return RideResponse.from(ride);
    }

    // ─── Start ──────────────────────────────────────────────────────────────

    @Transactional
    public RideResponse startRide(UUID rideId, UUID riderId) {
        int updated = rideRepository.startRideIfAccepted(rideId, riderId);

        if (updated == 0) {
            Ride ride = findByIdOrThrow(rideId);
            assertIsAssignedRider(ride, riderId);
            throw new IllegalArgumentException(
                    "Ride must be ACCEPTED before it can be started. Current status: " + ride.getStatus());
        }

        Ride ride = findByIdOrThrow(rideId);
        log.info("Ride {} started by rider {}", rideId, riderId);
        broadcastStatus(ride);
        return RideResponse.from(ride);
    }

    // ─── Complete ───────────────────────────────────────────────────────────

    @Transactional
    public RideResponse completeRide(UUID rideId, UUID riderId) {
        int updated = rideRepository.completeRideIfInProgress(rideId, riderId);

        if (updated == 0) {
            Ride ride = findByIdOrThrow(rideId);
            assertIsAssignedRider(ride, riderId);
            throw new IllegalArgumentException(
                    "Ride must be IN_PROGRESS before it can be completed. Current status: " + ride.getStatus());
        }

        Ride ride = findByIdOrThrow(rideId);

        if (ride.getDropoffLatitude() != null && ride.getDropoffLongitude() != null) {
            double distance = DistanceCalculator.haversineKm(
                    ride.getPickupLatitude().doubleValue(),
                    ride.getPickupLongitude().doubleValue(),
                    ride.getDropoffLatitude().doubleValue(),
                    ride.getDropoffLongitude().doubleValue());
            BigDecimal distanceKm = BigDecimal.valueOf(distance).setScale(2, java.math.RoundingMode.HALF_UP);
            BigDecimal fare = fareCalculationService.calculateFare(distanceKm);

            ride.setDistanceKm(distanceKm);
            ride.setFareAmount(fare);
            ride = rideRepository.save(ride);

            log.info("Ride {} fare calculated: {}km -> K{}", rideId, distanceKm, fare);
        }

        log.info("Ride {} completed by rider {}", rideId, riderId);
        broadcastStatus(ride);
        notifyCustomerPush(ride, "Ride completed", "Your ride is complete. Thanks for riding with SafeRide!");
        return RideResponse.from(ride);
    }

    // ─── Cancel ─────────────────────────────────────────────────────────────

    @Transactional
    public RideResponse cancelRide(UUID rideId, UUID userId, boolean isAdmin, CancelRideRequest request) {
        Ride ride = findByIdOrThrow(rideId);

        boolean isCustomer = ride.getCustomer().getId().equals(userId);
        boolean isRider = ride.getRider() != null && ride.getRider().getId().equals(userId);

        if (!isCustomer && !isRider && !isAdmin) {
            throw new AccessDeniedException("You are not a participant in this ride.");
        }
        if (ride.getStatus() == Ride.RideStatus.COMPLETED || ride.getStatus() == Ride.RideStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "This ride is already " + ride.getStatus() + " and cannot be cancelled.");
        }

        Ride.CancelledBy cancelledBy = isAdmin
                ? Ride.CancelledBy.ADMIN
                : (isCustomer ? Ride.CancelledBy.CUSTOMER : Ride.CancelledBy.RIDER);

        ride.setStatus(Ride.RideStatus.CANCELLED);
        ride.setCancellationReason(request.getReason());
        ride.setCancelledBy(cancelledBy);
        ride = rideRepository.save(ride);

        log.info("Ride {} cancelled by {} ({})", rideId, cancelledBy, userId);
        broadcastStatus(ride);
        return RideResponse.from(ride);
    }

    // ─── Fare Estimate ─────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public FareEstimateResponse estimateFare(BigDecimal pickupLat, BigDecimal pickupLng,
                                              BigDecimal dropoffLat, BigDecimal dropoffLng) {
        double distance = DistanceCalculator.haversineKm(
                pickupLat.doubleValue(), pickupLng.doubleValue(),
                dropoffLat.doubleValue(), dropoffLng.doubleValue());
        BigDecimal distanceKm = BigDecimal.valueOf(distance).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal fare = fareCalculationService.calculateFare(distanceKm);

        return FareEstimateResponse.builder()
                .distanceKm(distanceKm)
                .estimatedFare(fare)
                .build();
    }

    // ─── Rider Dashboard Stats ──────────────────────────────────────────────

    /**
     * Both figures are recomputed live from `rides` on every call -- no
     * stored counters to drift out of sync (same principle as RatingService's
     * plain-mean recompute). "Today" is anchored to Africa/Lusaka, not UTC,
     * since a UTC day boundary would flip mid-afternoon for a rider in Zambia.
     */
    @Transactional(readOnly = true)
    public RiderDashboardStatsResponse getRiderDashboardStats(UUID riderId) {
        long totalRides = rideRepository.countByRiderIdAndStatus(riderId, Ride.RideStatus.COMPLETED);

        Instant startOfDay = LocalDate.now(RIDER_TIMEZONE)
                .atStartOfDay(RIDER_TIMEZONE)
                .toInstant();
        BigDecimal todayEarnings = rideRepository.sumTodayEarnings(riderId, startOfDay);

        return RiderDashboardStatsResponse.builder()
                .totalRides(totalRides)
                .todayEarnings(todayEarnings)
                .build();
    }

    // ─── Expiry Sweep ───────────────────────────────────────────────────────

    @Scheduled(fixedDelayString = "${saferide.ride.expiry-sweep-interval-ms:10000}")
    @Transactional
    public void expireStaleRequests() {
        Instant cutoff = Instant.now().minusSeconds(requestTimeoutSeconds);
        List<UUID> staleIds = rideRepository.findStaleRequestedRideIds(cutoff);

        for (UUID rideId : staleIds) {
            int updated = rideRepository.expireRideIfRequested(rideId);
            if (updated == 1) {
                Ride ride = findByIdOrThrow(rideId);
                log.info("Ride {} expired after {}s with no rider response", rideId, requestTimeoutSeconds);
                broadcastStatus(ride);
            }
        }
    }

    // ─── Reads ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public RideResponse getRide(UUID rideId, UUID userId, boolean isAdmin) {
        Ride ride = findByIdOrThrow(rideId);

        boolean isCustomer = ride.getCustomer().getId().equals(userId);
        boolean isRider = ride.getRider() != null && ride.getRider().getId().equals(userId);

        if (!isCustomer && !isRider && !isAdmin) {
            throw new AccessDeniedException("You are not a participant in this ride.");
        }
        Vehicle vehicle = ride.getVehicleId() != null
                ? vehicleRepository.findById(ride.getVehicleId()).orElse(null)
                : null;
        return RideResponse.from(ride, vehicle);
    }

    @Transactional(readOnly = true)
    public List<RideResponse> getActiveRides(UUID userId) {
        return rideRepository.findActiveRidesForUser(userId, ACTIVE_STATUSES)
                .stream()
                .map(RideResponse::from)
                .toList();
    }

    /**
     * Platform-wide active rides, for admin ride monitoring. Unlike
     * getActiveRides(userId), not scoped to any single customer or rider.
     */
    @Transactional(readOnly = true)
    public List<RideResponse> getAllActiveRides() {
        return rideRepository.findAllActiveRides(ACTIVE_STATUSES)
                .stream()
                .map(RideResponse::from)
                .toList();
    }

    /**
     * All rides platform-wide, optionally filtered by status and a date
     * range -- for admin Trip Report exports (GET /admin/rides). Reuses
     * RideRepository.findAllRidesForAdmin(); from/to default the same way
     * getHistory() does when the caller omits them.
     */
    @Transactional(readOnly = true)
    public Page<RideResponse> getAllRidesForAdmin(Ride.RideStatus status, Instant from, Instant to, Pageable pageable) {
        Instant effectiveFrom = from != null ? from : Instant.EPOCH;
        Instant effectiveTo = to != null ? to : Instant.now();
        return rideRepository.findAllRidesForAdmin(status, effectiveFrom, effectiveTo, pageable)
                .map(RideResponse::from);
    }

    public Page<RideResponse> getHistory(UUID userId, Instant from, Instant to, Pageable pageable) {
        Instant effectiveFrom = from != null ? from : Instant.EPOCH;
        Instant effectiveTo = to != null ? to : Instant.now();
        return rideRepository.findHistoryForUser(userId, effectiveFrom, effectiveTo, pageable)
                .map(RideResponse::from);
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private void broadcastStatus(Ride ride) {
        messagingTemplate.convertAndSend(
                "/topic/rides/" + ride.getId() + "/status", RideResponse.from(ride));
    }

    /**
     * Push to the CUSTOMER side of a ride (accept/complete), separate from
     * notifyNearbyRiders/notifyTargetedRider which push to RIDERS. Silently
     * no-ops if the customer's fcmToken is unset, same as PushNotificationService.
     */
    private void notifyCustomerPush(Ride ride, String title, String body) {
        notificationService.sendPush(
                ride.getCustomer().getFcmToken(),
                title,
                body,
                Map.of("type", "RIDE_STATUS", "rideId", ride.getId().toString())
        );
    }

    private Ride findByIdOrThrow(UUID rideId) {
        return rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId.toString()));
    }

    private void assertIsAssignedRider(Ride ride, UUID riderId) {
        if (ride.getRider() == null || !ride.getRider().getId().equals(riderId)) {
            throw new AccessDeniedException("You are not the assigned rider for this ride.");
        }
    }
}
