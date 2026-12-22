package com.terrawatch.disaster.dto;

import com.terrawatch.disaster.entity.DisasterIncident;
import jakarta.validation.constraints.*;

public record DisasterReportRequest(
    @NotBlank @Size(max = 180) String title,
    @NotNull DisasterIncident.DisasterType disasterType,
    @NotNull DisasterIncident.Severity severity,
    @DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
    @DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
    @DecimalMin("0.1") @DecimalMax("200.0") double impactRadiusKm,
    @Min(0) @Max(500000) int estimatedAffected,
    @Size(max = 2000) String notes,
    @Size(max = 160) String provisionalVillageName,
    @Min(0) @Max(50000) int estimatedHouseholds
) {}
