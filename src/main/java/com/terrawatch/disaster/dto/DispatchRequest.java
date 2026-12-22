package com.terrawatch.disaster.dto;

import jakarta.validation.constraints.NotNull;

public record DispatchRequest(
    @NotNull Long incidentId,
    @NotNull Long rescueTeamId
) {}
