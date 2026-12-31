package com.saferide.backend.auth.dto;

import com.saferide.backend.user.model.User;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GoogleLoginRequest {
    @NotBlank
    private String credential;

    // Used only if Google sign-in creates an account. Existing account roles are preserved.
    private User.Role role = User.Role.CUSTOMER;
}
