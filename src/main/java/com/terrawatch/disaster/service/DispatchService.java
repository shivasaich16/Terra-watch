package com.terrawatch.disaster.service;

import com.terrawatch.disaster.dto.RouteSummary;
import com.terrawatch.disaster.entity.*;
import com.terrawatch.disaster.repository.DisasterIncidentRepository;
import com.terrawatch.disaster.repository.DispatchAssignmentRepository;
import com.terrawatch.disaster.repository.RescueTeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
public class DispatchService {

    private final DisasterIncidentRepository incidentRepo;
    private final RescueTeamRepository teamRepo;
    private final DispatchAssignmentRepository dispatchRepo;
    private final GoogleMapsPlatformService mapsService;
    private final NotificationService notificationService;

    public DispatchService(
            DisasterIncidentRepository incidentRepo,
            RescueTeamRepository teamRepo,
            DispatchAssignmentRepository dispatchRepo,
            GoogleMapsPlatformService mapsService,
            NotificationService notificationService
    ) {
        this.incidentRepo = incidentRepo;
        this.teamRepo = teamRepo;
        this.dispatchRepo = dispatchRepo;
        this.mapsService = mapsService;
        this.notificationService = notificationService;
    }

    @Transactional
    public DispatchAssignment dispatchTeam(Long incidentId, Long rescueTeamId, User dispatcher) {
        DisasterIncident incident = incidentRepo.findById(incidentId)
            .orElseThrow(() -> new IllegalArgumentException("Incident not found"));
        RescueTeam team = teamRepo.findById(rescueTeamId)
            .orElseThrow(() -> new IllegalArgumentException("Rescue team not found"));

        if (team.getStatus() != RescueTeam.Status.AVAILABLE) {
            throw new IllegalStateException("Rescue team is not currently available");
        }

        RouteSummary route = mapsService.computeRoute(
            team.getBaseLatitude().doubleValue(),
            team.getBaseLongitude().doubleValue(),
            incident.getLatitude().doubleValue(),
            incident.getLongitude().doubleValue()
        );

        DispatchAssignment assignment = new DispatchAssignment();
        assignment.setIncident(incident);
        assignment.setRescueTeam(team);
        assignment.setAssignedBy(dispatcher);
        assignment.setDistanceKm(BigDecimal.valueOf(route.distanceKm()).setScale(2, RoundingMode.HALF_UP));
        assignment.setEtaMinutes(route.etaMinutes());
        assignment.setRoutePolyline(route.encodedPolyline());
        assignment.setAssignmentStatus(DispatchAssignment.AssignmentStatus.DISPATCHED);

        team.setStatus(RescueTeam.Status.EN_ROUTE);
        incident.setStatus(DisasterIncident.Status.DISPATCHED);
        teamRepo.save(team);
        incidentRepo.save(incident);
        DispatchAssignment saved = dispatchRepo.save(assignment);

        notificationService.emitAlert(
            AuthorityAlert.AlertType.TEAM_DISPATCHED,
            incident.getSeverity(),
            "Dispatched " + team.getCallsign() + " to " + incident.getIncidentCode(),
            String.format("ETA %d min (%.2f km). Verify field route before departure.", route.etaMinutes(), route.distanceKm()),
            incident,
            incident.getUnregisteredVillage()
        );
        notificationService.broadcastDispatch(Map.of(
            "dispatchId", saved.getId(),
            "incidentId", incident.getId(),
            "teamId", team.getId(),
            "callsign", team.getCallsign(),
            "distanceKm", route.distanceKm(),
            "etaMinutes", route.etaMinutes(),
            "status", saved.getAssignmentStatus().name()
        ));
        return saved;
    }
}
