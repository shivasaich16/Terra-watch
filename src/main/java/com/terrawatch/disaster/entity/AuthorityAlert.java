package com.terrawatch.disaster.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "authority_alerts")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class AuthorityAlert {
    public enum AlertType { UNREGISTERED_VILLAGE, INCIDENT_REPORTED, TEAM_DISPATCHED, STATUS_UPDATE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DisasterIncident.Severity severity;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id")
    private DisasterIncident incident;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unregistered_village_id")
    private UnregisteredVillage unregisteredVillage;

    @Column(nullable = false)
    private boolean acknowledged = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "acknowledged_by_id")
    private User acknowledgedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    public Long getId() { return id; }
    public AlertType getAlertType() { return alertType; }
    public void setAlertType(AlertType alertType) { this.alertType = alertType; }
    public DisasterIncident.Severity getSeverity() { return severity; }
    public void setSeverity(DisasterIncident.Severity severity) { this.severity = severity; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public DisasterIncident getIncident() { return incident; }
    public void setIncident(DisasterIncident incident) { this.incident = incident; }
    public UnregisteredVillage getUnregisteredVillage() { return unregisteredVillage; }
    public void setUnregisteredVillage(UnregisteredVillage unregisteredVillage) { this.unregisteredVillage = unregisteredVillage; }
    public boolean isAcknowledged() { return acknowledged; }
    public void setAcknowledged(boolean acknowledged) { this.acknowledged = acknowledged; }
    public User getAcknowledgedBy() { return acknowledgedBy; }
    public void setAcknowledgedBy(User acknowledgedBy) { this.acknowledgedBy = acknowledgedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(Instant acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
}
