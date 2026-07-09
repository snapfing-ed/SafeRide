package com.saferide.backend.rating.service;

import com.saferide.backend.rating.dto.RateRideRequest;
import com.saferide.backend.rating.dto.RatingResponse;
import com.saferide.backend.rating.model.Rating;
import com.saferide.backend.rating.repository.RatingRepository;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RatingService {

    private final RatingRepository ratingRepository;
    private final RideRepository rideRepository;
    private final RiderProfileRepository riderProfileRepository;

    @Transactional
    public RatingResponse rateRide(UUID rideId, UUID customerId, RateRideRequest request) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId.toString()));

        if (!ride.getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("Only the customer on this ride can rate it.");
        }
        if (ride.getStatus() != Ride.RideStatus.COMPLETED) {
            throw new IllegalArgumentException(
                    "Only completed rides can be rated. Current status: " + ride.getStatus());
        }
        if (ride.getRider() == null) {
            // Shouldn't happen for a COMPLETED ride, but don't trust invariants blindly.
            throw new IllegalStateException("This ride has no assigned rider and cannot be rated.");
        }
        if (ratingRepository.existsByRideId(rideId)) {
            throw new IllegalArgumentException("This ride has already been rated.");
        }

        Rating rating = Rating.builder()
                .ride(ride)
                .customer(ride.getCustomer())
                .rider(ride.getRider())
                .score(request.getScore())
                .review(request.getReview())
                .build();

        rating = ratingRepository.save(rating);
        log.info("Ride {} rated {} by customer {}", rideId, request.getScore(), customerId);

        recalculateRiderAggregate(ride.getRider().getId());

        return RatingResponse.from(rating);
    }

    /**
     * Recomputed from scratch on every new rating rather than an incremental
     * running average — avoids BigDecimal rounding drift over hundreds of
     * ratings and avoids a subtle race where two concurrent ratings could
     * corrupt an incrementally-updated count.
     */
    private void recalculateRiderAggregate(UUID riderId) {
        Double avgScore = ratingRepository.findAverageScoreByRiderId(riderId);
        long ratingCount = ratingRepository.countByRiderId(riderId);

        RiderProfile profile = riderProfileRepository.findByUserId(riderId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", riderId.toString()));

        BigDecimal rounded = avgScore != null
                ? BigDecimal.valueOf(avgScore).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        profile.setAverageRating(rounded);
        profile.setTotalRides((int) ratingCount);
        riderProfileRepository.save(profile);

        log.info("Recalculated rider {} aggregate: avg={}, count={}", riderId, rounded, ratingCount);
    }
}
