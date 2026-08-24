package com.saferide.backend.user.service;

import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.dto.ChangePasswordRequest;
import com.saferide.backend.user.dto.UpdateUserRequest;
import com.saferide.backend.user.dto.UserProfileResponse;
import com.saferide.backend.document.service.FileStorageService;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RideRepository rideRepository;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = findById(userId);
        long totalRides = rideRepository.countByCustomerIdAndStatus(userId, Ride.RideStatus.COMPLETED);
        return UserProfileResponse.fromUser(user, totalRides);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateUserRequest request) {
        User user = findById(userId);

        if (!user.getEmail().equalsIgnoreCase(request.getEmail()) &&
                userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already in use.");
        }

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail().toLowerCase().trim());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setEmergencyContactName(request.getEmergencyContactName());
        user.setEmergencyContactPhone(request.getEmergencyContactPhone());

        user = userRepository.save(user);
        log.info("User {} updated their profile.", user.getEmail());
        long totalRides = rideRepository.countByCustomerIdAndStatus(userId, Ride.RideStatus.COMPLETED);
        return UserProfileResponse.fromUser(user, totalRides);
    }

    /**
     * Replaces (or sets for the first time) the user's profile photo.
     * Works for any role -- the field lives on User, not on a
     * role-specific profile, unlike the rider document-upload flow.
     */
    @Transactional
    public UserProfileResponse uploadProfilePhoto(UUID userId, MultipartFile file) {
        User user = findById(userId);

        if (user.getProfilePhotoUrl() != null) {
            fileStorageService.delete(user.getProfilePhotoUrl());
        }

        String storedPath = fileStorageService.store(file, "profile-photos");
        user.setProfilePhotoUrl(storedPath);
        user = userRepository.save(user);

        log.info("User {} updated their profile photo.", user.getEmail());
        long totalRides = rideRepository.countByCustomerIdAndStatus(userId, Ride.RideStatus.COMPLETED);
        return UserProfileResponse.fromUser(user, totalRides);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = findById(userId);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Password changed for user: {}", user.getEmail());
    }

    /**
     * Stores the device's current FCM registration token, overwriting
     * any previous one -- single-device-per-user for now (see V16
     * migration comment). Called on login and on token refresh from
     * the mobile app.
     */
    @Transactional
    public void updateFcmToken(UUID userId, String fcmToken) {
        User user = findById(userId);
        user.setFcmToken(fcmToken);
        userRepository.save(user);
        log.info("FCM token updated for user: {}", user.getEmail());
    }

    @Transactional(readOnly = true)
    public User findById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));
    }

    @Transactional(readOnly = true)
    public User findEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", email));
    }
}
