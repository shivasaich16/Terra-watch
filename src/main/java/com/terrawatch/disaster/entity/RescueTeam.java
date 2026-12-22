package com.terrawatch.disaster.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rescue_teams")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class RescueTeam {
    public enum Specialty { MEDICAL, SEARCH_RESCUE, EVACUATION, HAZMAT, AERIAL_SUPPORT }
    public enum Status { AVAILABLE, EN_ROUTE, ON_SITE, OFF_DUTY }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String callsign;

    @Column(name = "team_name", nullable = false, length = 160)
    private String teamName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Specialty specialty;

    @Column(name = "base_latitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal baseLatitude;

    @Column(name = "base_longitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal baseLongitude;

    @Column(nullable = false)
    private int capacity = 12;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.AVAILABLE;

    @Column(name = "commander_name", length = 120)
    private String commanderName;

    @Column(name = "radio_channel", length = 40)
    private String radioChannel;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getCallsign() { return callsign; }
    public void setCallsign(String callsign) { this.callsign = callsign; }
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    public Specialty getSpecialty() { return specialty; }
    public void setSpecialty(Specialty specialty) { this.specialty = specialty; }
    public BigDecimal getBaseLatitude() { return baseLatitude; }
    public void setBaseLatitude(BigDecimal baseLatitude) { this.baseLatitude = baseLatitude; }
    public BigDecimal getBaseLongitude() { return baseLongitude; }
    public void setBaseLongitude(BigDecimal baseLongitude) { this.baseLongitude = baseLongitude; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getCommanderName() { return commanderName; }
    public void setCommanderName(String commanderName) { this.commanderName = commanderName; }
    public String getRadioChannel() { return radioChannel; }
    public void setRadioChannel(String radioChannel) { this.radioChannel = radioChannel; }
    public Instant getUpdatedAt() { return updatedAt; }
}
