
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.LivrableForm;
import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.service.LivrableService;
import tn.iit.gestionstages.service.StageService;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Controller
@RequestMapping("/stages/{stageId}/livrables")
public class LivrableMvcController {

    private final LivrableService livrableService;
    private final StageService stageService;

    public LivrableMvcController(
            LivrableService livrableService,
            StageService stageService) {

        this.livrableService = livrableService;
        this.stageService = stageService;
    }

    // ===== LISTE DES LIVRABLES =====

    @GetMapping
    public String liste(
            @PathVariable Long stageId,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                "erreur", "Stage introuvable"
            );

            return "redirect:/stages";
        }

        model.addAttribute(
            "livrables",
            livrableService.listerLivrables(stageId)
        );

        return "livrables/list";
    }

    // ===== FORMULAIRE AJOUT =====

    @GetMapping("/nouveau")
    public String nouveau(
            @PathVariable Long stageId,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                "erreur", "Stage introuvable"
            );

            return "redirect:/stages";
        }

        model.addAttribute(
            "livrableForm",
            new LivrableForm()
        );

        return "livrables/form";
    }

    // ===== AJOUTER =====

    @PostMapping
    public String ajouter(
            @PathVariable Long stageId,
            @Valid @ModelAttribute("livrableForm")
                LivrableForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                "erreur", "Stage introuvable"
            );

            return "redirect:/stages";
        }

        if (errors.hasErrors()) {
            return "livrables/form";
        }

        try {
            livrableService.ajouterLivrable(
                stageId,
                form
            );

            flash.addFlashAttribute(
                "succes",
                "Livrable déposé avec succès"
            );

            return "redirect:/stages/"
                    + stageId + "/livrables";

        } catch (IllegalArgumentException ex) {

            errors.reject(
                "business",
                ex.getMessage()
            );

            return "livrables/form";
        }
    }

    // ===== FORMULAIRE MODIFIER =====

    @GetMapping("/{id}/modifier")
    public String formulaireModification(
            @PathVariable Long stageId,
            @PathVariable Long id,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                "erreur", "Stage introuvable"
            );

            return "redirect:/stages";
        }

        try {
            Livrable livrable =
                livrableService.chercherLivrable(
                    stageId,
                    id
                );

            model.addAttribute(
                "livrableForm",
                toForm(livrable)
            );

            model.addAttribute("editId", id);

            return "livrables/form";

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );

            return "redirect:/stages/"
                    + stageId + "/livrables";
        }
    }

    // ===== MODIFIER =====

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long stageId,
            @PathVariable Long id,
            @Valid @ModelAttribute("livrableForm")
                LivrableForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes flash) {

        if (!chargerStage(stageId, model)) {
            flash.addFlashAttribute(
                "erreur", "Stage introuvable"
            );

            return "redirect:/stages";
        }

        model.addAttribute("editId", id);

        if (errors.hasErrors()) {
            return "livrables/form";
        }

        try {
            livrableService.modifierLivrable(
                stageId,
                id,
                form
            );

            flash.addFlashAttribute(
                "succes",
                "Livrable modifié avec succès"
            );

            return "redirect:/stages/"
                    + stageId + "/livrables";

        } catch (IllegalArgumentException ex) {

            errors.reject(
                "business",
                ex.getMessage()
            );

            return "livrables/form";

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );

            return "redirect:/stages/"
                    + stageId + "/livrables";
        }
    }

    // ===== SUPPRIMER =====

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long stageId,
            @PathVariable Long id,
            RedirectAttributes flash) {

        try {
            livrableService.supprimerLivrable(
                stageId,
                id
            );

            flash.addFlashAttribute(
                "succes",
                "Livrable supprimé avec succès"
            );

        } catch (ResourceNotFoundException ex) {

            flash.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );
        }

        return "redirect:/stages/"
                + stageId + "/livrables";
    }

    // ===== CHARGER LE STAGE =====

    private boolean chargerStage(
            Long stageId,
            Model model) {

        var stage = stageService.chercherStage(stageId);

        if (stage.isEmpty()) {
            return false;
        }

        model.addAttribute("stage", stage.get());
        model.addAttribute("stageId", stageId);

        return true;
    }

    // ===== ENTITY -> FORM =====

    private LivrableForm toForm(Livrable livrable) {

        LivrableForm form = new LivrableForm();

        form.setTitre(livrable.getTitre());
        form.setDescription(
            livrable.getDescription()
        );
        form.setLien(livrable.getLien());

        return form;
    }
}
