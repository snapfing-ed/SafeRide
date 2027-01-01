package com.saferide.backend.user.repository;

import com.saferide.backend.user.model.UserIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserIdentityRepository extends JpaRepository<UserIdentity, UUID> {
    Optional<UserIdentity> findByProviderAndIssuerAndSubject(String provider, String issuer, String subject);
    boolean existsByUser_IdAndProvider(UUID userId, String provider);
}
