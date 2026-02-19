package com.saferide.backend.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Core user entity for SafeRide.
 *
 * All three user types (RIDER, CUSTOMER, ADMIN) share this table.
 * Role-specific data lives in separate profile tables.
 *
 * Matches V1__create_users_table.sql migration.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** True = account is active and can be used. False = pending or deactivated. */
    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    /** True = admin has suspended this account (riders who violate terms). */
    @Column(nullable = false)
    @Builder.Default
    private boolean suspended = false;

    // ─── Role Enum ────────────────────────────────────────────────────────

    public enum Role {
        RIDER,
        CUSTOMER,
        ADMIN
    }
}