package com.saferide.backend.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateFcmTokenRequest {

    @NotBlank(message = "fcmToken is required")
    private String fcmToken;
}
