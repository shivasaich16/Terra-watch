package com.terrawatch.disaster.service;

import com.terrawatch.disaster.entity.AuthorityAlert;
import com.terrawatch.disaster.entity.DisasterIncident;
import com.terrawatch.disaster.entity.UnregisteredVillage;
import com.terrawatch.disaster.repository.AuthorityAlertRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class NotificationService {

    private final AuthorityAlertRepository alertRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(AuthorityAlertRepository alertRepository, SimpMessagingTemplate messagingTemplate) {
        this.alertRepository = alertRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public AuthorityAlert emitAlert(
            AuthorityAlert.AlertType type,
            DisasterIncident.Severity severity,
            String title,
            String message,
            DisasterIncident incident,
            UnregisteredVillage village
    ) {
        AuthorityAlert alert = new AuthorityAlert();
        alert.setAlertType(type);
        alert.setSeverity(severity);
        alert.setTitle(title);
        alert.setMessage(message);
        alert.setIncident(incident);
        alert.setUnregisteredVillage(village);
        AuthorityAlert saved = alertRepository.save(alert);

        messagingTemplate.convertAndSend("/topic/alerts", Map.of(
            "id", saved.getId(),
            "alertType", saved.getAlertType().name(),
            "severity", saved.getSeverity().name(),
            "title", saved.getTitle(),
            "message", saved.getMessage(),
            "createdAt", saved.getCreatedAt().toString()
        ));
        return saved;
    }

    public void broadcastDispatch(Map<String, Object> payload) {
        messagingTemplate.convertAndSend("/topic/dispatches", payload);
    }
}
