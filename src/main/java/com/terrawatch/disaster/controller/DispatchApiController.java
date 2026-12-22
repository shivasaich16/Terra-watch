package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.DispatchRequest;
import com.terrawatch.disaster.entity.DisasterIncident;
import com.terrawatch.disaster.entity.DispatchAssignment;
import com.terrawatch.disaster.entity.RescueTeam;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.DisasterIncidentRepository;
import com.terrawatch.disaster.repository.DispatchAssignmentRepository;
import com.terrawatch.disaster.repository.RescueTeamRepository;
import com.terrawatch.disaster.repository.UserRepository;
import com.terrawatch.disaster.service.DispatchService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DispatchApiController {

    private final DispatchService dispatchService;
    private final DispatchAssignmentRepository dispatchRepo;
    private final RescueTeamRepository teamRepo;
    private final DisasterIncidentRepository incidentRepo;
    private final UserRepository userRepo;

    public DispatchApiController(
            DispatchService dispatchService,
            DispatchAssignmentRepository dispatchRepo,
            RescueTeamRepository teamRepo,
            DisasterIncidentRepository incidentRepo,
            UserRepository userRepo
    ) {
        this.dispatchService = dispatchService;
        this.dispatchRepo = dispatchRepo;
        this.teamRepo = teamRepo;
        this.incidentRepo = incidentRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/dispatch")
    public List<DispatchAssignment> listDispatches() {
        return dispatchRepo.findAllByOrderByDispatchedAtDesc();
    }

    @PostMapping("/dispatch")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUTHORITY')")
    public ResponseEntity<DispatchAssignment> dispatch(
            @Valid @RequestBody DispatchRequest req,
            Authentication auth
    ) {
        User user = auth != null ? userRepo.findByEmail(auth.getName()).orElse(null) : null;
        return ResponseEntity.ok(dispatchService.dispatchTeam(req.incidentId(), req.rescueTeamId(), user));
    }

    @PatchMapping("/dispatch/{id}/status")
    public ResponseEntity<?> updateDispatchStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        DispatchAssignment.AssignmentStatus next;
        try {
            next = DispatchAssignment.AssignmentStatus.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid dispatch status."));
        }
        return dispatchRepo.findWithDetailsById(id).map(dsp -> {
            dsp.setAssignmentStatus(next);
            RescueTeam team = dsp.getRescueTeam();
            DisasterIncident incident = dsp.getIncident();
            if (next == DispatchAssignment.AssignmentStatus.ON_SITE) {
                dsp.setArrivedAt(Instant.now());
                if (team != null) team.setStatus(RescueTeam.Status.ON_SITE);
            } else if (next == DispatchAssignment.AssignmentStatus.COMPLETED) {
                dsp.setCompletedAt(Instant.now());
                if (team != null) team.setStatus(RescueTeam.Status.AVAILABLE);
                if (incident != null) {
                    incident.setStatus(DisasterIncident.Status.CONTAINED);
                    incidentRepo.save(incident);
                }
            } else if (next == DispatchAssignment.AssignmentStatus.EN_ROUTE
                    || next == DispatchAssignment.AssignmentStatus.DISPATCHED) {
                if (team != null) team.setStatus(RescueTeam.Status.EN_ROUTE);
            }
            if (team != null) teamRepo.save(team);
            return ResponseEntity.ok((Object) dispatchRepo.save(dsp));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/teams")
    public List<RescueTeam> listTeams() {
        return teamRepo.findAllByOrderByStatusAscCallsignAsc();
    }

    @PatchMapping("/teams/{id}/status")
    public ResponseEntity<?> updateTeamStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        RescueTeam.Status next;
        try {
            next = RescueTeam.Status.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid team status."));
        }
        return teamRepo.findById(id).map(team -> {
            team.setStatus(next);
            return ResponseEntity.ok((Object) teamRepo.save(team));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
