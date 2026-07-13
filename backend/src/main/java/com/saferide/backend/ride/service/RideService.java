package com.saferide.backend.ride.service;

import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.ride.dto.CancelRideRequest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import com.saferide.backend.ride.dto.NewRideRequestEvent;
import com.saferide.backend.ride.dto.RideResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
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

    @Value("${saferide.ride.search-radius-km:5.0}")
    private double searchRadiusKm;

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

        notifyNearbyRiders(ride);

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
        }
        log.info("Notified {} nearby riders for ride {} (email + WebSocket)", nearby.size(), ride.getId());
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
        log.info("Ride {} completed by rider {}", rideId, riderId);
        broadcastStatus(ride);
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

    // ─── Reads ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public RideResponse getRide(UUID rideId, UUID userId, boolean isAdmin) {
        Ride ride = findByIdOrThrow(rideId);

        boolean isCustomer = ride.getCustomer().getId().equals(userId);
        boolean isRider = ride.getRider() != null && ride.getRider().getId().equals(userId);

        if (!isCustomer && !isRider && !isAdmin) {
            throw new AccessDeniedException("You are not a participant in this ride.");
        }
        return RideResponse.from(ride);
    }

    @Transactional(readOnly = true)
    public List<RideResponse> getActiveRides(UUID userId) {
        return rideRepository.findActiveRidesForUser(userId, ACTIVE_STATUSES)
                .stream()
                .map(RideResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<RideResponse> getHistory(UUID userId, Instant from, Instant to, Pageable pageable) {
        Instant effectiveFrom = from != null ? from : Instant.EPOCH;
        Instant effectiveTo = to != null ? to : Instant.now();
        return rideRepository.findHistoryForUser(userId, effectiveFrom, effectiveTo, pageable)
                .map(RideResponse::from);
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    /**
     * Broadcasts the ride's current state to /topic/rides/{rideId}/status.
     * Both the customer and rider apps subscribe to this topic once a ride
     * exists, so accept/start/complete/cancel all show up live without
     * either side polling GET /rides/{id}.
     */
    private void broadcastStatus(Ride ride) {
        messagingTemplate.convertAndSend(
                "/topic/rides/" + ride.getId() + "/status", RideResponse.from(ride));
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
