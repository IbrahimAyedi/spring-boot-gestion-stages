
package tn.iit.gestionstages.controller.mvc;

import java.time.LocalDateTime;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.ObservationForm;
import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

import tn.iit.gestionstages.service.ObservationService;
import tn.iit.gestionstages.service.StageService;
import tn.iit.gestionstages.service.MesStagesService;

@Controller
@RequestMapping("/stages/{stageId}/observations")
public class ObservationMvcController {

    // ===== DEPENDENCIES =====

    private final ObservationService observationService;
    private final StageService stageService;
    private final MesStagesService mesStagesService;

    // ===== CONSTRUCTOR =====

    public ObservationMvcController(
            ObservationService observationService,
            StageService stageService,
            MesStagesService mesStagesService) {

        this.observationService = observationService;
        this.stageService = stageService;
        this.mesStagesService = mesStagesService;
    }

    // ===== AFFICHER LES OBSERVATIONS =====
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
                "observations",
                observationService.listerObservations(stageId)
        );

        return "observations/list";
    }

    // ===== FORMULAIRE AJOUT =====
    // ADMIN et ENSEIGNANT autorisé

    @GetMapping("/nouveau")
    public String nouveau(
            @PathVariable Long stageId,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        // Vérification avant ouverture du formulaire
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

        ObservationForm form = new ObservationForm();

        form.setDateObservation(
                LocalDateTime.now()
                        .withSecond(0)
                        .withNano(0)
        );

        model.addAttribute(
                "observationForm",
                form
        );

        return "observations/form";
    }

    // ===== AJOUTER UNE OBSERVATION =====
    // ADMIN et ENSEIGNANT autorisé

    @PostMapping
    public String ajouter(
            @PathVariable Long stageId,
            @Valid @ModelAttribute("observationForm")
                    ObservationForm form,
            BindingResult errors,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        // Vérification avant toute écriture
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
            return "observations/form";
        }

        try {

            observationService.ajouterObservation(
                    authentication,
                    stageId,
                    toEntity(form)
            );

            flash.addFlashAttribute(
                    "succes",
                    "Observation ajoutée avec succès"
            );

            return "redirect:/stages/"
                    + stageId + "/observations";

        } catch (IllegalArgumentException ex) {

            errors.reject(
                    "business",
                    ex.getMessage()
            );

            return "observations/form";
        } catch (ResourceNotFoundException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
            return "redirect:" + returnUrl(authentication);
        }
    }

    // ===== FORMULAIRE MODIFIER =====
    // ADMIN uniquement via SecurityConfig

    @GetMapping("/{id}/modifier")
    public String formulaireModification(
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

            Observation observation =
                    observationService.chercherObservation(
                            stageId,
                            id
                    );

            model.addAttribute(
                    "observationForm",
                    toForm(observation)
            );

            model.addAttribute("editId", id);

            return "observations/form";

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                    "erreur",
                    ex.getMessage()
            );

            return "redirect:/stages/"
                    + stageId + "/observations";
        }
    }

    // ===== ENREGISTRER MODIFICATION =====
    // ADMIN uniquement via SecurityConfig

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long stageId,
            @PathVariable Long id,
            @Valid @ModelAttribute("observationForm")
                    ObservationForm form,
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
            return "observations/form";
        }

        try {

            observationService.modifierObservation(
                    stageId,
                    id,
                    toEntity(form)
            );

            flash.addFlashAttribute(
                    "succes",
                    "Observation modifiée avec succès"
            );

            return "redirect:/stages/"
                    + stageId + "/observations";

        } catch (IllegalArgumentException ex) {

            errors.reject(
                    "business",
                    ex.getMessage()
            );

            return "observations/form";

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                    "erreur",
                    ex.getMessage()
            );

            return "redirect:/stages/"
                    + stageId + "/observations";
        }
    }

    // ===== SUPPRIMER UNE OBSERVATION =====
    // ADMIN uniquement via SecurityConfig

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long stageId,
            @PathVariable Long id,
            RedirectAttributes flash) {

        try {

            observationService.supprimerObservation(
                    stageId,
                    id
            );

            flash.addFlashAttribute(
                    "succes",
                    "Observation supprimée avec succès"
            );

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                    "erreur",
                    ex.getMessage()
            );
        }

        return "redirect:/stages/"
                + stageId + "/observations";
    }

    // ===== CHARGER LE STAGE =====

    private boolean chargerStage(
            Long stageId,
            Model model) {

        var stage = stageService.chercherStage(stageId);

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

    private Observation toEntity(
            ObservationForm form) {

        Observation observation = new Observation();

        observation.setContenu(
                form.getContenu()
        );

        observation.setRecommandation(
                form.getRecommandation()
        );

        observation.setDateObservation(
                form.getDateObservation()
        );

        return observation;
    }

    // ===== ENTITY -> FORM =====

    private ObservationForm toForm(
            Observation observation) {

        ObservationForm form = new ObservationForm();

        form.setContenu(
                observation.getContenu()
        );

        form.setRecommandation(
                observation.getRecommandation()
        );

        form.setDateObservation(
                observation.getDateObservation()
        );

        return form;
    }
}
