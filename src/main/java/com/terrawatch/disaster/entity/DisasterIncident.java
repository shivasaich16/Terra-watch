package com.terrawatch.disaster.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "disaster_incidents")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class DisasterIncident {
    public enum DisasterType { FLOOD, LANDSLIDE, WILDFIRE, EARTHQUAKE, CYCLONE, DAM_BREACH }
    public enum Severity { LOW, MODERATE, HIGH, CRITICAL }
    public enum Status { OPEN, DISPATCHED, CONTAINED, RESOLVED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_code", nullable = false, unique = true, length = 64)
    private String incidentCode;

    @Column(nullable = false, length = 180)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "disaster_type", nullable = false)
    private DisasterType disasterType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.OPEN;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "impact_radius_km", nullable = false, precision = 6, scale = 2)
    private BigDecimal impactRadiusKm = BigDecimal.valueOf(3.0);

    @Column(name = "estimated_affected", nullable = false)
    private int estimatedAffected;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unregistered_village_id")
    private UnregisteredVillage unregisteredVillage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_by_id")
    private User reportedBy;

    @Column(name = "reported_at", nullable = false, updatable = false)
    private Instant reportedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getIncidentCode() { return incidentCode; }
    public void setIncidentCode(String incidentCode) { this.incidentCode = incidentCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public DisasterType getDisasterType() { return disasterType; }
    public void setDisasterType(DisasterType disasterType) { this.disasterType = disasterType; }
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public BigDecimal getImpactRadiusKm() { return impactRadiusKm; }
    public void setImpactRadiusKm(BigDecimal impactRadiusKm) { this.impactRadiusKm = impactRadiusKm; }
    public int getEstimatedAffected() { return estimatedAffected; }
    public void setEstimatedAffected(int estimatedAffected) { this.estimatedAffected = estimatedAffected; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public UnregisteredVillage getUnregisteredVillage() { return unregisteredVillage; }
    public void setUnregisteredVillage(UnregisteredVillage unregisteredVillage) { this.unregisteredVillage = unregisteredVillage; }
    public User getReportedBy() { return reportedBy; }
    public void setReportedBy(User reportedBy) { this.reportedBy = reportedBy; }
    public Instant getReportedAt() { return reportedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
