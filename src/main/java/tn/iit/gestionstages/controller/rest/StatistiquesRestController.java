package tn.iit.gestionstages.controller.rest;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.iit.gestionstages.dto.StatistiquesResponse;
import tn.iit.gestionstages.service.DashboardService;

@RestController
public class StatistiquesRestController {

    private final DashboardService dashboardService;

    public StatistiquesRestController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/api/statistiques")
    public StatistiquesResponse statistiques() {
        Map<String, Long> compteurs = dashboardService.statistiques();
        return new StatistiquesResponse(
                compteurs.get("etudiants"),
                compteurs.get("enseignants"),
                compteurs.get("entreprises"),
                compteurs.get("stages"),
                compteurs.get("reunions"),
                compteurs.get("observations"),
                compteurs.get("etapes"),
                compteurs.get("livrables"));
    }
}
