package com.saferide.backend.rating.dto;

import com.saferide.backend.rating.model.Rating;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class RatingResponse {

    private UUID id;
    private UUID rideId;
    private UUID riderId;
    private String riderName;
    private Integer score;
    private String review;
    private Instant createdAt;

    public static RatingResponse from(Rating rating) {
        return RatingResponse.builder()
                .id(rating.getId())
                .rideId(rating.getRide().getId())
                .riderId(rating.getRider().getId())
                .riderName(rating.getRider().getFirstName() + " " + rating.getRider().getLastName())
                .score(rating.getScore())
                .review(rating.getReview())
                .createdAt(rating.getCreatedAt())
                .build();
    }
}
