
package tn.iit.gestionstages.controller.mvc;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import tn.iit.gestionstages.service.DashboardService;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(
            DashboardService dashboardService) {

        this.dashboardService = dashboardService;
    }

    // ===== TABLEAU DE BORD =====

    @GetMapping("/dashboard")
    public String afficherDashboard(
            Authentication authentication,
            Model model) {

        boolean admin = aRole(authentication, "ROLE_ADMIN");
        model.addAttribute("admin", admin);
        model.addAttribute("enseignant", aRole(authentication, "ROLE_ENSEIGNANT"));
        model.addAttribute("etudiant", aRole(authentication, "ROLE_ETUDIANT"));
        if (admin) {
            model.addAttribute("stats", dashboardService.statistiques());
        }

        return "dashboard/index";
    }

    private boolean aRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }
}
