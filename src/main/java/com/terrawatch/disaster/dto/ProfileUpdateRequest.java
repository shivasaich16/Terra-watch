package com.terrawatch.disaster.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
    @NotBlank @Size(min = 2, max = 120) String fullName,
    @NotBlank @Email @Size(max = 180) String email,
    @Size(max = 120) String department,
    @Size(max = 120) String assignedRegion,
    @Size(max = 40) String phone,
    @Size(max = 40) String radioCallsign
) {}
