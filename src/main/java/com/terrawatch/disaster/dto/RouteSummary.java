package com.terrawatch.disaster.dto;

public record RouteSummary(
    boolean success,
    double distanceKm,
    int etaMinutes,
    String encodedPolyline,
    boolean estimatedFallback,
    boolean quotaExceeded
) {}
