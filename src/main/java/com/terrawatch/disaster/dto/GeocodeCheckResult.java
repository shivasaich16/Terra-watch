package com.terrawatch.disaster.dto;

public record GeocodeCheckResult(
    boolean success,
    String formattedAddress,
    String locality,
    boolean appearsUnmapped,
    boolean quotaExceeded
) {}
