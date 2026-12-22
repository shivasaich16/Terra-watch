package com.terrawatch.disaster.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FieldReportRequest(
        @NotBlank String reportType,
        @NotBlank String urgency,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 1500) String summary,
        @Min(0) @Max(50000) int affectedCount,
        @Size(max = 300) String suppliesNeeded,
        Double latitude,
        Double longitude
) {}
