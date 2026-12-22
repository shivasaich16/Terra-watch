package com.terrawatch.disaster.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StaffRegisterRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Pattern(regexp = "^[+]?[0-9\\s\\-()]{10,20}$", message = "Provide a valid mobile number (10-15 digits).") String phone,
        @Size(max = 120) String department,
        @Size(max = 40) String radioCallsign,
        @Size(max = 120) String assignedRegion,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotBlank @Size(min = 8, max = 128) String confirmPassword
) {}
