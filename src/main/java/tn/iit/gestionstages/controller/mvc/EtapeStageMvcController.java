
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.EtapeStageForm;
import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.service.EtapeStageService;
import tn.iit.gestionstages.service.MesStagesService;
import tn.iit.gestionstages.service.StageService;
import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Controller
@RequestMapping("/stages/{stageId}/etapes")
public class EtapeStageMvcController {

    private final EtapeStageService etapeService;
    private final StageService stageService;
    private final MesStagesService mesStagesService;

    public EtapeStageMvcController(
            EtapeStageService etapeService,
            StageService stageService,
            MesStagesService mesStagesService) {

        this.etapeService = etapeService;
        this.stageService = stageService;
        this.mesStagesService = mesStagesService;
    }

    // ===== LISTER =====

    @GetMapping
    public String liste(
            @PathVariable Long stageId,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!admin) {
            model.addAttribute("stage", mesStagesService.chercherStageEnseignant(authentication.getName(), stageId));
            model.addAttribute("stageId", stageId);
        } else if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute("erreur", "Stage introuvable");
            return "redirect:/stages";
        }

        model.addAttribute("admin", admin);
        model.addAttribute(
            "etapes",
            etapeService.listerEtapes(stageId)
        );

        return "etapes/list";
    }

    @PostMapping("/{id}/valider")
    public String valider(
            @PathVariable Long stageId,
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes flash) {
        try {
            etapeService.validerEtape(authentication.getName(), stageId, id);
            flash.addFlashAttribute("succes", "Étape validée.");
        } catch (BusinessConflictException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/stages/" + stageId + "/etapes";
    }

    // ===== FORMULAIRE AJOUT =====

    @GetMapping("/nouveau")
    public String nouveau(
            @PathVariable Long stageId,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute("erreur", "Stage introuvable");
            return "redirect:/stages";
        }

        model.addAttribute("etapeForm", new EtapeStageForm());

        return "etapes/form";
    }

    // ===== AJOUTER =====

    @PostMapping
    public String ajouter(
            @PathVariable Long stageId,
            @Valid @ModelAttribute("etapeForm")
                EtapeStageForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute("erreur", "Stage introuvable");
            return "redirect:/stages";
        }

        if (errors.hasErrors()) {
            return "etapes/form";
        }

        try {
            etapeService.ajouterEtape(stageId, form);

            flash.addFlashAttribute(
                "succes",
                "Étape ajoutée avec succès"
            );

            return "redirect:/stages/" + stageId + "/etapes";

        } catch (IllegalArgumentException ex) {
            errors.reject("business", ex.getMessage());
            return "etapes/form";
        }
    }

    // ===== FORMULAIRE MODIFICATION =====

    @GetMapping("/{id}/modifier")
    public String formulaireModification(
            @PathVariable Long stageId,
            @PathVariable Long id,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute("erreur", "Stage introuvable");
            return "redirect:/stages";
        }

        try {
            EtapeStage etape =
                etapeService.chercherEtape(stageId, id);

            EtapeStageForm form = new EtapeStageForm();

            form.setTitre(etape.getTitre());
            form.setDescription(etape.getDescription());
            form.setOrdre(etape.getOrdre());
            form.setStatut(
                String.valueOf(etape.getStatut())
            );

            model.addAttribute("etapeForm", form);
            model.addAttribute("editId", id);
            ajouterStatutDeclare(etape, model);

            return "etapes/form";

        } catch (ResourceNotFoundException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
            return "redirect:/stages/" + stageId + "/etapes";
        }
    }

    // ===== MODIFIER =====

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long stageId,
            @PathVariable Long id,
            @Valid @ModelAttribute("etapeForm")
                EtapeStageForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute("erreur", "Stage introuvable");
            return "redirect:/stages";
        }

        model.addAttribute("editId", id);

        try {
            if (!errors.hasErrors()) {
                try {
                    etapeService.modifierEtape(stageId, id, form);
                    flash.addFlashAttribute("succes", "Étape modifiée avec succès");
                    return "redirect:/stages/" + stageId + "/etapes";
                } catch (IllegalArgumentException ex) {
                    errors.reject("business", ex.getMessage());
                }
            }

            ajouterStatutDeclare(etapeService.chercherEtape(stageId, id), model);
            return "etapes/form";
        } catch (ResourceNotFoundException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
            return "redirect:/stages/" + stageId + "/etapes";
        }
    }

    private void ajouterStatutDeclare(EtapeStage etape, Model model) {
        if (etape.getCommentaireAvancement() != null) {
            model.addAttribute("statutDeclare", etape.getStatut());
        }
    }

    // ===== SUPPRIMER =====

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long stageId,
            @PathVariable Long id,
            RedirectAttributes flash) {

        try {
            etapeService.supprimerEtape(stageId, id);

            flash.addFlashAttribute(
                "succes",
                "Étape supprimée avec succès"
            );

        } catch (ResourceNotFoundException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }

        return "redirect:/stages/" + stageId + "/etapes";
    }

    // ===== CHARGER LE STAGE =====

    private boolean chargerStage(Long stageId, Model model) {

        var stage = stageService.chercherStage(stageId);

        if (stage.isEmpty()) {
            return false;
        }

        model.addAttribute("stage", stage.get());
        model.addAttribute("stageId", stageId);

        return true;
    }
}
