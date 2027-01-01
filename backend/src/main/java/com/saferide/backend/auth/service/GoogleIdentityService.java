package com.saferide.backend.auth.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.model.UserIdentity;
import com.saferide.backend.user.repository.UserIdentityRepository;
import com.saferide.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class GoogleIdentityService {
    private static final String PROVIDER = "google";
    private static final String GOOGLE_ISSUER = "https://accounts.google.com";

    private final UserRepository userRepository;
    private final UserIdentityRepository identityRepository;
    private final RiderProfileRepository riderProfileRepository;

    @Value("${saferide.google.client-id:}")
    private String clientId;

    @Transactional
    public User resolveUser(String credential, User.Role requestedRole) {
        GoogleIdToken.Payload payload = verify(credential);
        String subject = payload.getSubject();
        String email = payload.getEmail().trim().toLowerCase(Locale.ROOT);

        UserIdentity linked = identityRepository
                .findByProviderAndIssuerAndSubject(PROVIDER, GOOGLE_ISSUER, subject)
                .orElse(null);
        if (linked != null) {
            return linked.getUser();
        }

        User user = userRepository.findByEmail(email).orElseGet(() -> createUser(payload, email, requestedRole));
        if (identityRepository.existsByUser_IdAndProvider(user.getId(), PROVIDER)) {
            throw new IllegalArgumentException("This SafeRide account is already linked to a different Google account.");
        }

        UserIdentity identity = new UserIdentity();
        identity.setUser(user);
        identity.setProvider(PROVIDER);
        identity.setIssuer(GOOGLE_ISSUER);
        identity.setSubject(subject);
        identityRepository.save(identity);
        return user;
    }

    private GoogleIdToken.Payload verify(String credential) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalStateException("Google sign-in is not configured on this server.");
        }
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(java.util.List.of(clientId))
                    .build();
            GoogleIdToken token = verifier.verify(credential);
            if (token == null || !Boolean.TRUE.equals(token.getPayload().getEmailVerified())) {
                throw new IllegalArgumentException("Google did not provide a valid verified email.");
            }
            return token.getPayload();
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalArgumentException("Google sign-in could not be verified.", exception);
        }
    }

    private User createUser(GoogleIdToken.Payload payload, String email, User.Role requestedRole) {
        User.Role role = requestedRole == User.Role.RIDER ? User.Role.RIDER : User.Role.CUSTOMER;
        String firstName = value(payload.get("given_name"), "SafeRide");
        String lastName = value(payload.get("family_name"), "User");
        User user = User.builder()
                .email(email)
                .passwordHash(null)
                .firstName(firstName)
                .lastName(lastName)
                .role(role)
                .active(true)
                .suspended(false)
                .build();
        userRepository.save(user);
        if (role == User.Role.RIDER) {
            riderProfileRepository.save(RiderProfile.builder()
                    .user(user)
                    .licenseNumber(null)
                    .verificationStatus(RiderProfile.VerificationStatus.BASIC_PENDING)
                    .build());
        }
        return user;
    }

    private String value(Object value, String fallback) {
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }
}
