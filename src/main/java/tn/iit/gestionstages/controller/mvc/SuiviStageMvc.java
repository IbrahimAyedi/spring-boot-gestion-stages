package tn.iit.gestionstages.controller.mvc;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.service.StageService;

@Component
public class SuiviStageMvc {

    private final StageService stageService;

    public SuiviStageMvc(StageService stageService) {
        this.stageService = stageService;
    }

    // Le contrôleur vérifie les droits avant de préparer la vue.
    public boolean chargerStage(Long stageId, Model model, RedirectAttributes flash) {
        var stage = stageService.chercherStage(stageId);
        if (stage.isEmpty()) {
            flash.addFlashAttribute("erreur", "Stage introuvable");
            return false;
        }
        model.addAttribute("stage", stage.get());
        model.addAttribute("stageId", stageId);
        return true;
    }

    public boolean preparerVue(Long stageId, Authentication authentication,
            Model model, RedirectAttributes flash) {
        model.addAttribute("admin", estAdmin(authentication));
        model.addAttribute("returnUrl", urlRetour(authentication));
        return chargerStage(stageId, model, flash);
    }

    public String urlRetour(Authentication authentication) {
        return estAdmin(authentication) ? "/stages" : "/mes-stages";
    }

    public boolean estAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
