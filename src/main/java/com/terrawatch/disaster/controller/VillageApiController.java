package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.VillageScanRequest;
import com.terrawatch.disaster.entity.UnregisteredVillage;
import com.terrawatch.disaster.repository.UnregisteredVillageRepository;
import com.terrawatch.disaster.service.VillageDetectionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/villages")
public class VillageApiController {

    private final UnregisteredVillageRepository unregRepo;
    private final VillageDetectionService detectionService;

    public VillageApiController(UnregisteredVillageRepository unregRepo, VillageDetectionService detectionService) {
        this.unregRepo = unregRepo;
        this.detectionService = detectionService;
    }

    @GetMapping
    public List<UnregisteredVillage> listVillages() {
        return unregRepo.findAllByOrderByDetectedAtDesc();
    }

    @GetMapping("/{id}")
    public ResponseEntity<UnregisteredVillage> getVillage(@PathVariable Long id) {
        return unregRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping(value = "/scan", consumes = "application/json")
    public ResponseEntity<UnregisteredVillage> scanCoordinatesJson(@Valid @RequestBody VillageScanRequest req) {
        return detectionService.detectAndFlag(
                req.latitude(), req.longitude(), req.provisionalName(), req.estimatedHouseholds(),
                UnregisteredVillage.Source.SATELLITE_SCAN
        ).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping(value = "/scan", params = {"lat", "lng"})
    public ResponseEntity<UnregisteredVillage> scanCoordinates(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "0") int households
    ) {
        return detectionService.detectAndFlag(lat, lng, name, households, UnregisteredVillage.Source.PIN_DROP)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUTHORITY')")
    public ResponseEntity<UnregisteredVillage> verify(@PathVariable Long id) {
        return unregRepo.findById(id).map(v -> {
            v.setVerificationStatus(UnregisteredVillage.VerificationStatus.VERIFIED);
            v.setVerifiedAt(Instant.now());
            return ResponseEntity.ok(unregRepo.save(v));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUTHORITY')")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        UnregisteredVillage.VerificationStatus next;
        try {
            next = UnregisteredVillage.VerificationStatus.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid verification status."));
        }
        return unregRepo.findById(id).map(v -> {
            v.setVerificationStatus(next);
            if (next == UnregisteredVillage.VerificationStatus.VERIFIED
                    || next == UnregisteredVillage.VerificationStatus.REGISTERED) {
                v.setVerifiedAt(Instant.now());
            }
            return ResponseEntity.ok((Object) unregRepo.save(v));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
