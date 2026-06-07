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
    private User.Role role;
    private boolean active;
    private boolean suspended;

    public static UserProfileResponse fromUser(User user) {
        return UserProfileResponse.builder()
                .id(user.getId().toString())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .active(user.isActive())
                .suspended(user.isSuspended())
                .build();
    }
}