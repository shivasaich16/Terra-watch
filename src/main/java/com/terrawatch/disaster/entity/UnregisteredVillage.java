package com.terrawatch.disaster.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "unregistered_villages")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class UnregisteredVillage {
    public enum Source { SATELLITE_SCAN, FIELD_REPORT, PIN_DROP }
    public enum VerificationStatus { DETECTED, AUTHORITY_NOTIFIED, VERIFIED, REGISTERED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "detection_code", nullable = false, unique = true, length = 64)
    private String detectionCode;

    @Column(name = "provisional_name", nullable = false, length = 160)
    private String provisionalName;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "nearest_registered_name", length = 160)
    private String nearestRegisteredName;

    @Column(name = "distance_from_nearest_km", precision = 7, scale = 2)
    private BigDecimal distanceFromNearestKm;

    @Column(name = "estimated_households", nullable = false)
    private int estimatedHouseholds;

    @Column(name = "geocode_reference")
    private String geocodeReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Source source = Source.SATELLITE_SCAN;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    private VerificationStatus verificationStatus = VerificationStatus.DETECTED;

    @Column(name = "detected_at", nullable = false, updatable = false)
    private Instant detectedAt = Instant.now();

    @Column(name = "verified_at")
    private Instant verifiedAt;

    public Long getId() { return id; }
    public String getDetectionCode() { return detectionCode; }
    public void setDetectionCode(String detectionCode) { this.detectionCode = detectionCode; }
    public String getProvisionalName() { return provisionalName; }
    public void setProvisionalName(String provisionalName) { this.provisionalName = provisionalName; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public String getNearestRegisteredName() { return nearestRegisteredName; }
    public void setNearestRegisteredName(String nearestRegisteredName) { this.nearestRegisteredName = nearestRegisteredName; }
    public BigDecimal getDistanceFromNearestKm() { return distanceFromNearestKm; }
    public void setDistanceFromNearestKm(BigDecimal distanceFromNearestKm) { this.distanceFromNearestKm = distanceFromNearestKm; }
    public int getEstimatedHouseholds() { return estimatedHouseholds; }
    public void setEstimatedHouseholds(int estimatedHouseholds) { this.estimatedHouseholds = estimatedHouseholds; }
    public String getGeocodeReference() { return geocodeReference; }
    public void setGeocodeReference(String geocodeReference) { this.geocodeReference = geocodeReference; }
    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public Instant getDetectedAt() { return detectedAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
}
