
package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.config.AppProperties;
import com.terrawatch.disaster.repository.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PortalMvcController {

    private final DisasterIncidentRepository incidentRepo;
    private final RegisteredVillageRepository registeredRepo;
    private final UnregisteredVillageRepository unregRepo;
    private final RescueTeamRepository teamRepo;
    private final DispatchAssignmentRepository dispatchRepo;
    private final AuthorityAlertRepository alertRepo;
    private final AppProperties props;

    public PortalMvcController(
            DisasterIncidentRepository incidentRepo,
            RegisteredVillageRepository registeredRepo,
            UnregisteredVillageRepository unregRepo,
            RescueTeamRepository teamRepo,
            DispatchAssignmentRepository dispatchRepo,
            AuthorityAlertRepository alertRepo,
            AppProperties props
    ) {
        this.incidentRepo = incidentRepo;
        this.registeredRepo = registeredRepo;
        this.unregRepo = unregRepo;
        this.teamRepo = teamRepo;
        this.dispatchRepo = dispatchRepo;
        this.alertRepo = alertRepo;
        this.props = props;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("activePage", "overview");
        model.addAttribute("mapsApiKey", props.getMaps().getApiKey());
        model.addAttribute("mapId", props.getMaps().getMapId());

        model.addAttribute("incidents",
                incidentRepo.findAllByOrderByReportedAtDesc());

        model.addAttribute("registeredVillages",
                registeredRepo.findAll());

        model.addAttribute("villages",
                unregRepo.findAllByOrderByDetectedAtDesc());

        model.addAttribute("teams",
                teamRepo.findAllByOrderByStatusAscCallsignAsc());

        model.addAttribute("alerts",
                alertRepo.findTop50ByOrderByCreatedAtDesc());

        model.addAttribute("unackedCount",
                alertRepo.countByAcknowledgedFalse());

        return "index";
    }

    @GetMapping("/incidents")
    public String incidents(Model model) {
        model.addAttribute("activePage", "incidents");
        model.addAttribute("incidents",
                incidentRepo.findAllByOrderByReportedAtDesc());
        return "incidents";
    }

    @GetMapping("/villages")
    public String villages(Model model) {
        model.addAttribute("activePage", "villages");
        model.addAttribute("villages",
                unregRepo.findAllByOrderByDetectedAtDesc());
        return "villages";
    }

    @GetMapping("/dispatch")
    public String dispatch(Model model) {
        model.addAttribute("activePage", "dispatch");
        model.addAttribute("assignments",
                dispatchRepo.findAllByOrderByDispatchedAtDesc());
        model.addAttribute("incidents",
                incidentRepo.findAllByOrderByReportedAtDesc());
        model.addAttribute("teams",
                teamRepo.findAllByOrderByStatusAscCallsignAsc());
        return "dispatch";
    }
}
