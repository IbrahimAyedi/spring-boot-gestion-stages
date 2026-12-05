
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.ReunionForm;
import tn.iit.gestionstages.entity.Reunion;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

import tn.iit.gestionstages.service.ReunionService;
import tn.iit.gestionstages.service.StageService;
import tn.iit.gestionstages.service.MesStagesService;

@Controller
@RequestMapping("/stages/{stageId}/reunions")
public class ReunionMvcController {

    // ===== DEPENDENCIES =====

    private final ReunionService reunionService;
    private final StageService stageService;
    private final MesStagesService mesStagesService;

    // ===== CONSTRUCTOR =====

    public ReunionMvcController(
            ReunionService reunionService,
            StageService stageService,
            MesStagesService mesStagesService) {

        this.reunionService = reunionService;
        this.stageService = stageService;
        this.mesStagesService = mesStagesService;
    }

    // ===== LISTE DES REUNIONS =====
    // ADMIN : tous les stages
    // ENSEIGNANT : uniquement ses stages

    @GetMapping
    public String liste(
            @PathVariable Long stageId,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        // Vérification des autorisations
        mesStagesService.verifierAccesSuiviStage(
                authentication,
                stageId
        );
        ajouterNavigation(model, authentication);

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                    "erreur",
                    "Stage introuvable"
            );
            return "redirect:" + returnUrl(authentication);
        }

        model.addAttribute(
                "reunions",
                reunionService.listerReunions(stageId)
        );

        return "reunions/list";
    }

    // ===== FORMULAIRE AJOUT =====
    // ADMIN et ENSEIGNANT autorisé

    @GetMapping("/nouveau")
    public String nouveau(
            @PathVariable Long stageId,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        // Vérification avant accès au formulaire
        mesStagesService.verifierAccesSuiviStage(
                authentication,
                stageId
        );
        ajouterNavigation(model, authentication);

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                    "erreur",
                    "Stage introuvable"
            );
            return "redirect:" + returnUrl(authentication);
        }

        model.addAttribute(
                "reunionForm",
                new ReunionForm()
        );

        return "reunions/form";
    }

    // ===== AJOUTER UNE REUNION =====
    // ADMIN et ENSEIGNANT autorisé

    @PostMapping
    public String ajouter(
            @PathVariable Long stageId,
            @Valid @ModelAttribute("reunionForm")
                    ReunionForm form,
            BindingResult errors,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        // Vérification avant toute modification
        mesStagesService.verifierAccesSuiviStage(
                authentication,
                stageId
        );
        ajouterNavigation(model, authentication);

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                    "erreur",
                    "Stage introuvable"
            );
            return "redirect:" + returnUrl(authentication);
        }

        if (errors.hasErrors()) {
            return "reunions/form";
        }

        try {

            reunionService.ajouterReunion(
                    stageId,
                    toEntity(form)
            );

            flash.addFlashAttribute(
                    "succes",
                    "Réunion ajoutée avec succès"
            );

            return "redirect:/stages/"
                    + stageId + "/reunions";

        } catch (IllegalArgumentException ex) {

            errors.reject(
                    "business",
                    ex.getMessage()
            );

            return "reunions/form";
        }
    }

    // ===== FORMULAIRE MODIFIER =====
    // ADMIN uniquement via SecurityConfig

    @GetMapping("/{id}/modifier")
    public String formulaireModifier(
            @PathVariable Long stageId,
            @PathVariable Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        ajouterNavigation(model, authentication);
        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                    "erreur",
                    "Stage introuvable"
            );

            return "redirect:/stages";
        }

        try {

            Reunion reunion =
                    reunionService.chercherReunion(
                            stageId,
                            id
                    );

            model.addAttribute(
                    "reunionForm",
                    toForm(reunion)
            );

            model.addAttribute("editId", id);

            return "reunions/form";

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                    "erreur",
                    ex.getMessage()
            );

            return "redirect:/stages/"
                    + stageId + "/reunions";
        }
    }

    // ===== ENREGISTRER MODIFICATION =====
    // ADMIN uniquement via SecurityConfig

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long stageId,
            @PathVariable Long id,
            @Valid @ModelAttribute("reunionForm")
                    ReunionForm form,
            BindingResult errors,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        ajouterNavigation(model, authentication);
        if (!chargerStage(stageId, model)) {

            flash.addFlashAttribute(
                    "erreur",
                    "Stage introuvable"
            );

            return "redirect:/stages";
        }

        model.addAttribute("editId", id);

        if (errors.hasErrors()) {
            return "reunions/form";
        }

        try {

            reunionService.modifierReunion(
                    stageId,
                    id,
                    toEntity(form)
            );

            flash.addFlashAttribute(
                    "succes",
                    "Réunion modifiée avec succès"
            );

            return "redirect:/stages/"
                    + stageId + "/reunions";

        } catch (IllegalArgumentException ex) {

            errors.reject(
                    "business",
                    ex.getMessage()
            );

            return "reunions/form";

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                    "erreur",
                    ex.getMessage()
            );

            return "redirect:/stages/"
                    + stageId + "/reunions";
        }
    }

    // ===== SUPPRIMER UNE REUNION =====
    // ADMIN uniquement via SecurityConfig

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long stageId,
            @PathVariable Long id,
            RedirectAttributes flash) {

        try {

            reunionService.supprimerReunion(
                    stageId,
                    id
            );

            flash.addFlashAttribute(
                    "succes",
                    "Réunion supprimée avec succès"
            );

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                    "erreur",
                    ex.getMessage()
            );
        }

        return "redirect:/stages/"
                + stageId + "/reunions";
    }

    // ===== CHARGER LE STAGE =====

    private boolean chargerStage(
            Long stageId,
            Model model) {

        var stage = stageService.chercherStage(
                stageId
        );

        if (stage.isEmpty()) {
            return false;
        }

        model.addAttribute(
                "stage",
                stage.get()
        );

        model.addAttribute(
                "stageId",
                stageId
        );

        return true;
    }

    private void ajouterNavigation(Model model, Authentication authentication) {
        boolean admin = isAdmin(authentication);
        model.addAttribute("admin", admin);
        model.addAttribute("returnUrl", admin ? "/stages" : "/mes-stages");
    }

    private String returnUrl(Authentication authentication) {
        return isAdmin(authentication) ? "/stages" : "/mes-stages";
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    // ===== FORM -> ENTITY =====

    private Reunion toEntity(
            ReunionForm form) {

        Reunion reunion = new Reunion();

        reunion.setSujet(
                form.getSujet()
        );

        reunion.setDateReunion(
                form.getDateReunion()
        );

        reunion.setCompteRendu(
                form.getCompteRendu()
        );

        return reunion;
    }

    // ===== ENTITY -> FORM =====

    private ReunionForm toForm(
            Reunion reunion) {

        ReunionForm form = new ReunionForm();

        form.setSujet(
                reunion.getSujet()
        );

        form.setDateReunion(
                reunion.getDateReunion()
        );

        form.setCompteRendu(
                reunion.getCompteRendu()
        );

        return form;
    }
}
