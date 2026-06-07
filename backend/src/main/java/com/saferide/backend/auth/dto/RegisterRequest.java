package com.saferide.backend.auth.dto;

import com.saferide.backend.user.model.User;
import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * Request body for POST /api/v1/auth/register
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "First name and Last name is required")
    @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
    private String firstName;
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Must be a valid email address")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$",
            message = "Password must contain at least one uppercase letter, one lowercase letter, and one digit"
    )
    private String password;

    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "Must be a valid phone number")
    private String phoneNumber;

    @NotNull(message = "Role is required (RIDER or CUSTOMER)")
    private User.Role role;
}