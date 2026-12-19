package com.saferide.backend.rider.model;

import com.saferide.backend.shared.model.BaseEntity;
import com.saferide.backend.user.model.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rider_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiderProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "license_number", nullable = true, unique = true, length = 100)
    private String licenseNumber;

    @Column(name = "license_document_url", length = 500)
    private String licenseDocumentUrl;

    @Column(name = "permit_document_url", length = 500)
    private String permitDocumentUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    @Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "is_online", nullable = false)
    @Builder.Default
    private boolean online = false;

    @Column(name = "average_rating", precision = 3, scale = 2)
    @Builder.Default
    private BigDecimal averageRating = BigDecimal.ZERO;

    @Column(name = "total_rides", nullable = false)
    @Builder.Default
    private int totalRides = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    // â”€â”€â”€ Location Cache (Week 5) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    // Denormalized "last known position", overwritten on every location
    // update. Powers nearby-rider search without scanning location_history.
    @Column(name = "last_known_latitude", precision = 10, scale = 8)
    private BigDecimal lastKnownLatitude;

    @Column(name = "last_known_longitude", precision = 11, scale = 8)
    private BigDecimal lastKnownLongitude;

    @Column(name = "last_location_updated_at")
    private Instant lastLocationUpdatedAt;

    public enum VerificationStatus {
        BASIC_PENDING,
        ONBOARDING,
        PENDING,
        APPROVED,
        REJECTED,
        SUSPENDED
    }
}