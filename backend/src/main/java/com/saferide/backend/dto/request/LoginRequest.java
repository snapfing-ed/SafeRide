package com.saferide.backend.dto.request;

import jarkata.validation.constriants.Email;
import jarkata.validation.constriants.NotBlank;
import lombok.Data;

// Request body for POST /api/v1/auth/login

@Data
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Must be a valid email address")

    private String email;

    @NotBlank(message = "Passowrd is required")
    private  String password;
}