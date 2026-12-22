package com.terrawatch.disaster.service;

import com.terrawatch.disaster.config.AppProperties;
import com.terrawatch.disaster.dto.GeocodeCheckResult;
import com.terrawatch.disaster.entity.*;
import com.terrawatch.disaster.repository.RegisteredVillageRepository;
import com.terrawatch.disaster.repository.UnregisteredVillageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class VillageDetectionService {

    private final RegisteredVillageRepository registeredRepo;
    private final UnregisteredVillageRepository unregisteredRepo;
    private final GoogleMapsPlatformService mapsService;
    private final NotificationService notificationService;
    private final AppProperties props;

    public VillageDetectionService(
            RegisteredVillageRepository registeredRepo,
            UnregisteredVillageRepository unregisteredRepo,
            GoogleMapsPlatformService mapsService,
            NotificationService notificationService,
            AppProperties props
    ) {
        this.registeredRepo = registeredRepo;
        this.unregisteredRepo = unregisteredRepo;
        this.mapsService = mapsService;
        this.notificationService = notificationService;
        this.props = props;
    }

    @Transactional
    public Optional<UnregisteredVillage> detectAndFlag(
            double lat,
            double lng,
            String provisionalName,
            int estimatedHouseholds,
            UnregisteredVillage.Source source
    ) {
        List<RegisteredVillage> nearestList = registeredRepo.findNearestRegistered(lat, lng);
        double thresholdKm = props.getMaps().getDetectionRadiusKm();
        String nearestName = "None within registry";
        double nearestDistKm = 999.0;
        boolean outsideBoundary = true;

        if (!nearestList.isEmpty()) {
            RegisteredVillage nearest = nearestList.get(0);
            nearestName = nearest.getName();
            nearestDistKm = GoogleMapsPlatformService.haversineKm(
                lat, lng, nearest.getLatitude().doubleValue(), nearest.getLongitude().doubleValue()
            );
            double effectiveBoundary = Math.max(thresholdKm, nearest.getBoundaryRadiusKm().doubleValue());
            outsideBoundary = nearestDistKm > effectiveBoundary;
        }

        GeocodeCheckResult geo = mapsService.reverseGeocode(lat, lng);
        if (!outsideBoundary && !geo.appearsUnmapped()) {
            return Optional.empty();
        }

        UnregisteredVillage uv = new UnregisteredVillage();
        uv.setDetectionCode("UV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        uv.setProvisionalName(provisionalName != null && !provisionalName.isBlank()
            ? provisionalName.trim()
            : "Unregistered Sector " + String.format("%.3f, %.3f", lat, lng));
        uv.setLatitude(BigDecimal.valueOf(lat).setScale(7, RoundingMode.HALF_UP));
        uv.setLongitude(BigDecimal.valueOf(lng).setScale(7, RoundingMode.HALF_UP));
        uv.setNearestRegisteredName(nearestName);
        uv.setDistanceFromNearestKm(BigDecimal.valueOf(nearestDistKm == 999.0 ? 0.0 : nearestDistKm).setScale(2, RoundingMode.HALF_UP));
        uv.setEstimatedHouseholds(Math.max(0, estimatedHouseholds));
        uv.setGeocodeReference(geo.formattedAddress());
        uv.setSource(source);
        uv.setVerificationStatus(UnregisteredVillage.VerificationStatus.AUTHORITY_NOTIFIED);

        UnregisteredVillage saved = unregisteredRepo.save(uv);
        notificationService.emitAlert(
            AuthorityAlert.AlertType.UNREGISTERED_VILLAGE,
            DisasterIncident.Severity.HIGH,
            "Unregistered village detected: " + saved.getProvisionalName(),
            String.format("Satellite check flagged %.2f km outside %s. Local authorities notified.",
                saved.getDistanceFromNearestKm().doubleValue(), nearestName),
            null,
            saved
        );
        return Optional.of(saved);
    }
}
