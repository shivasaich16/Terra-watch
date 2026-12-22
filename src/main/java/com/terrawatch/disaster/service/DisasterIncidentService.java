package com.terrawatch.disaster.service;

import com.terrawatch.disaster.dto.DisasterReportRequest;
import com.terrawatch.disaster.entity.*;
import com.terrawatch.disaster.repository.DisasterIncidentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

@Service
public class DisasterIncidentService {

    private final DisasterIncidentRepository incidentRepo;
    private final VillageDetectionService villageDetectionService;
    private final NotificationService notificationService;

    public DisasterIncidentService(
            DisasterIncidentRepository incidentRepo,
            VillageDetectionService villageDetectionService,
            NotificationService notificationService
    ) {
        this.incidentRepo = incidentRepo;
        this.villageDetectionService = villageDetectionService;
        this.notificationService = notificationService;
    }

    @Transactional
    public DisasterIncident reportIncident(DisasterReportRequest req, User reporter) {
        Optional<UnregisteredVillage> detected = villageDetectionService.detectAndFlag(
            req.latitude(),
            req.longitude(),
            req.provisionalVillageName(),
            req.estimatedHouseholds(),
            UnregisteredVillage.Source.SATELLITE_SCAN
        );

        DisasterIncident incident = new DisasterIncident();
        incident.setIncidentCode("INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        incident.setTitle(req.title().trim());
        incident.setDisasterType(req.disasterType());
        incident.setSeverity(req.severity());
        incident.setStatus(DisasterIncident.Status.OPEN);
        incident.setLatitude(BigDecimal.valueOf(req.latitude()).setScale(7, RoundingMode.HALF_UP));
        incident.setLongitude(BigDecimal.valueOf(req.longitude()).setScale(7, RoundingMode.HALF_UP));
        incident.setImpactRadiusKm(BigDecimal.valueOf(req.impactRadiusKm()).setScale(2, RoundingMode.HALF_UP));
        incident.setEstimatedAffected(req.estimatedAffected());
        incident.setNotes(req.notes());
        incident.setReportedBy(reporter);
        detected.ifPresent(incident::setUnregisteredVillage);

        DisasterIncident saved = incidentRepo.save(incident);
        notificationService.emitAlert(
            AuthorityAlert.AlertType.INCIDENT_REPORTED,
            saved.getSeverity(),
            saved.getTitle(),
            "Incident " + saved.getIncidentCode() + " logged and awaiting rescue team dispatch.",
            saved,
            saved.getUnregisteredVillage()
        );
        return saved;
    }
}
