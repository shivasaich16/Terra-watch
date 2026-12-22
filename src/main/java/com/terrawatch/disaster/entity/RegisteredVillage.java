package com.terrawatch.disaster.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "registered_villages")
public class RegisteredVillage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "census_code", nullable = false, unique = true, length = 64)
    private String censusCode;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 120)
    private String district;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "boundary_radius_km", nullable = false, precision = 6, scale = 2)
    private BigDecimal boundaryRadiusKm = BigDecimal.valueOf(2.0);

    @Column(name = "estimated_population", nullable = false)
    private int estimatedPopulation;

    public Long getId() { return id; }
    public String getCensusCode() { return censusCode; }
    public void setCensusCode(String censusCode) { this.censusCode = censusCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public BigDecimal getBoundaryRadiusKm() { return boundaryRadiusKm; }
    public void setBoundaryRadiusKm(BigDecimal boundaryRadiusKm) { this.boundaryRadiusKm = boundaryRadiusKm; }
    public int getEstimatedPopulation() { return estimatedPopulation; }
    public void setEstimatedPopulation(int estimatedPopulation) { this.estimatedPopulation = estimatedPopulation; }
}
