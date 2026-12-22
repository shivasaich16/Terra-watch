package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.DisasterReportRequest;
import com.terrawatch.disaster.dto.GeocodeCheckResult;
import com.terrawatch.disaster.entity.AuthorityAlert;
import com.terrawatch.disaster.entity.DisasterIncident;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.AuthorityAlertRepository;
import com.terrawatch.disaster.repository.DisasterIncidentRepository;
import com.terrawatch.disaster.repository.UserRepository;
import com.terrawatch.disaster.service.DisasterIncidentService;
import com.terrawatch.disaster.service.GoogleMapsPlatformService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
public class DisasterApiController {

    private final DisasterIncidentRepository incidentRepo;
    private final DisasterIncidentService incidentService;
    private final AuthorityAlertRepository alertRepo;
    private final UserRepository userRepo;
    private final GoogleMapsPlatformService mapsService;

    public DisasterApiController(
            DisasterIncidentRepository incidentRepo,
            DisasterIncidentService incidentService,
            AuthorityAlertRepository alertRepo,
            UserRepository userRepo,
            GoogleMapsPlatformService mapsService
    ) {
        this.incidentRepo = incidentRepo;
        this.incidentService = incidentService;
        this.alertRepo = alertRepo;
        this.userRepo = userRepo;
        this.mapsService = mapsService;
    }

    @GetMapping("/incidents")
    public List<DisasterIncident> listIncidents() {
        return incidentRepo.findAllByOrderByReportedAtDesc();
    }

    @GetMapping("/incidents/{id}")
    public ResponseEntity<DisasterIncident> getIncident(@PathVariable Long id) {
        return incidentRepo.findWithDetailsById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/incidents")
    public ResponseEntity<DisasterIncident> createIncident(
            @Valid @RequestBody DisasterReportRequest req,
            Authentication auth
    ) {
        User user = auth != null ? userRepo.findByEmail(auth.getName()).orElse(null) : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.reportIncident(req, user));
    }

    @PatchMapping("/incidents/{id}/status")
    public ResponseEntity<?> updateIncidentStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        DisasterIncident.Status next;
        try {
            next = DisasterIncident.Status.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid incident status."));
        }
        return incidentRepo.findWithDetailsById(id).map(inc -> {
            inc.setStatus(next);
            return ResponseEntity.ok((Object) incidentRepo.save(inc));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/incidents/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteIncident(@PathVariable Long id) {
        if (!incidentRepo.existsById(id)) return ResponseEntity.notFound().build();
        incidentRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/maps/reverse-geocode")
    public GeocodeCheckResult reverseGeocode(@RequestParam double lat, @RequestParam double lng) {
        return mapsService.reverseGeocode(lat, lng);
    }

    @GetMapping("/alerts")
    public List<AuthorityAlert> listAlerts() {
        return alertRepo.findTop50ByOrderByCreatedAtDesc();
    }

    @GetMapping("/alerts/unread")
    public List<AuthorityAlert> listUnreadAlerts() {
        return alertRepo.findByAcknowledgedFalseOrderByCreatedAtDesc();
    }

    @PostMapping("/alerts/{id}/acknowledge")
    public ResponseEntity<AuthorityAlert> acknowledge(@PathVariable Long id, Authentication auth) {
        return alertRepo.findWithDetailsById(id).map(alert -> {
            alert.setAcknowledged(true);
            alert.setAcknowledgedAt(Instant.now());
            if (auth != null) {
                userRepo.findByEmail(auth.getName()).ifPresent(alert::setAcknowledgedBy);
            }
            return ResponseEntity.ok(alertRepo.save(alert));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
