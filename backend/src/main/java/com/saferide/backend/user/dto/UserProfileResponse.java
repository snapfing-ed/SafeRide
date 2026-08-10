package com.saferide.backend.user.dto;

import com.saferide.backend.user.model.User;
import lombok.Builder;
import lombok.Getter;  // was lombok.Getter

@Getter
@Builder
public class UserProfileResponse {
    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private User.Role role;
    private boolean active;
    private boolean suspended;
    private long totalRides;
    private String profilePhotoUrl;

    public static UserProfileResponse fromUser(User user) {
        return fromUser(user, 0L);
    }

    public static UserProfileResponse fromUser(User user, long totalRides) {
        return UserProfileResponse.builder()
                .id(user.getId().toString())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .emergencyContactName(user.getEmergencyContactName())
                .emergencyContactPhone(user.getEmergencyContactPhone())
                .role(user.getRole())
                .active(user.isActive())
                .suspended(user.isSuspended())
                .totalRides(totalRides)
                .profilePhotoUrl(user.getProfilePhotoUrl())
                .build();
    }
}