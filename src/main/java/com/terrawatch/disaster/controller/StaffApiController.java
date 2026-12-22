package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.FieldReportRequest;
import com.terrawatch.disaster.entity.FieldReport;
import com.terrawatch.disaster.entity.Role;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.FieldReportRepository;
import com.terrawatch.disaster.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api")
public class StaffApiController {

    private static final Set<String> VALID_DUTY = Set.of("ON_DUTY", "EN_ROUTE", "ON_SITE", "OFF_DUTY");

    private final UserRepository userRepo;
    private final FieldReportRepository reportRepo;

    public StaffApiController(UserRepository userRepo, FieldReportRepository reportRepo) {
        this.userRepo = userRepo;
        this.reportRepo = reportRepo;
    }

    @GetMapping("/staff/roster")
    public List<Map<String, Object>> staffRoster() {
        return userRepo.findAll().stream()
                .filter(u -> u.getRole() != Role.ROLE_ADMIN)
                .map(u -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", u.getId());
                    row.put("fullName", u.getFullName());
                    row.put("role", u.getRole().name());
                    row.put("radioCallsign", u.getRadioCallsign());
                    row.put("assignedRegion", u.getAssignedRegion());
                    row.put("dutyStatus", u.getDutyStatus());
                    row.put("shiftStartedAt", u.getShiftStartedAt());
                    return row;
                })
                .toList();
    }

    @PostMapping("/staff/shift")
    public ResponseEntity<Map<String, Object>> updateShift(@RequestBody Map<String, String> body, Authentication auth) {
        String next = body.getOrDefault("dutyStatus", "").trim().toUpperCase(Locale.ROOT);
        if (!VALID_DUTY.contains(next)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid duty status."));
        }
        User current = userRepo.findByEmail(auth.getName()).orElseThrow();
        current.setDutyStatus(next);
        if ("OFF_DUTY".equals(next)) {
            current.setShiftStartedAt(null);
        } else if (current.getShiftStartedAt() == null) {
            current.setShiftStartedAt(Instant.now());
        }
        userRepo.save(current);
        return ResponseEntity.ok(Map.of(
                "dutyStatus", current.getDutyStatus(),
                "shiftStartedAt", current.getShiftStartedAt() == null ? "" : current.getShiftStartedAt().toString()
        ));
    }

    @GetMapping("/field-reports")
    public List<FieldReport> listFieldReports() {
        return reportRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/field-reports")
    public ResponseEntity<FieldReport> createFieldReport(
            @Valid @RequestBody FieldReportRequest req,
            Authentication auth
    ) {
        User current = userRepo.findByEmail(auth.getName()).orElseThrow();
        FieldReport report = new FieldReport();
        report.setReportCode("SIT-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        report.setReportType(req.reportType().trim().toUpperCase(Locale.ROOT));
        report.setUrgency(req.urgency().trim().toUpperCase(Locale.ROOT));
        report.setTitle(req.title().trim());
        report.setSummary(req.summary().trim());
        report.setAffectedCount(req.affectedCount());
        report.setSuppliesNeeded(req.suppliesNeeded() == null ? "" : req.suppliesNeeded().trim());
        report.setLatitude(req.latitude());
        report.setLongitude(req.longitude());
        report.setSubmittedBy(current.getFullName());
        report.setSubmittedByEmail(current.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(reportRepo.save(report));
    }
}
