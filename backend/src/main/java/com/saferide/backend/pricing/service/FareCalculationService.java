package com.saferide.backend.pricing.service;

import com.saferide.backend.pricing.model.FareTier;
import com.saferide.backend.pricing.repository.FareTierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
@Service
@RequiredArgsConstructor
public class FareCalculationService {

    private final FareTierRepository fareTierRepository;

    /**
     * fare = base_fare + (per_km_rate * distance_km), tier selected by
     * distance band. Rounded to 2dp (currency precision). Throws if no
     * tier covers the distance -- shouldn't happen given the seeded
     * open-ended top tier, but fail loud rather than silently charge K0.
     */
    public BigDecimal calculateFare(BigDecimal distanceKm) {
        FareTier tier = fareTierRepository.findApplicableTier(distanceKm)
                .orElseThrow(() -> new IllegalStateException(
                        "No fare tier configured for distance " + distanceKm + "km"));

        BigDecimal fare = tier.getBaseFare()
                .add(tier.getPerKmRate().multiply(distanceKm))
                .setScale(2, RoundingMode.HALF_UP);

        log.debug("Fare for {}km via tier [{}-{}]: {}",
                distanceKm, tier.getMinDistanceKm(), tier.getMaxDistanceKm(), fare);
        return fare;
    }
}
