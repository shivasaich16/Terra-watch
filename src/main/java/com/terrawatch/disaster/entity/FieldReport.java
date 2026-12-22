package com.terrawatch.disaster.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "field_reports")
public class FieldReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_code", nullable = false, unique = true, length = 24)
    private String reportCode;

    @Column(name = "report_type", nullable = false, length = 40)
    private String reportType;

    @Column(nullable = false, length = 20)
    private String urgency;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String summary;

    @Column(name = "affected_count", nullable = false)
    private int affectedCount;

    @Column(name = "supplies_needed", length = 300)
    private String suppliesNeeded;

    private Double latitude;
    private Double longitude;

    @Column(name = "submitted_by", nullable = false, length = 120)
    private String submittedBy;

    @Column(name = "submitted_by_email", nullable = false, length = 180)
    private String submittedByEmail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }
    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public String getUrgency() { return urgency; }
    public void setUrgency(String urgency) { this.urgency = urgency; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public int getAffectedCount() { return affectedCount; }
    public void setAffectedCount(int affectedCount) { this.affectedCount = affectedCount; }
    public String getSuppliesNeeded() { return suppliesNeeded; }
    public void setSuppliesNeeded(String suppliesNeeded) { this.suppliesNeeded = suppliesNeeded; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }
    public String getSubmittedByEmail() { return submittedByEmail; }
    public void setSubmittedByEmail(String submittedByEmail) { this.submittedByEmail = submittedByEmail; }
    public Instant getCreatedAt() { return createdAt; }
}
