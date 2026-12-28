package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.LivrableForm;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.service.EspaceEtudiantService;
import tn.iit.gestionstages.service.LivrableService;

@Controller
@RequestMapping("/mon-stage")
public class EspaceEtudiantMvcController {
    private final EspaceEtudiantService espaceEtudiantService;

    public EspaceEtudiantMvcController(EspaceEtudiantService espaceEtudiantService) {
        this.espaceEtudiantService = espaceEtudiantService;
    }

    @GetMapping
    public String afficherEspaceEtudiant(
            Authentication authentication,
            Model model) {
        model.addAttribute(
                "stages",
                espaceEtudiantService.listerStages(authentication.getName()));
        model.addAttribute("username", authentication.getName());
        return "etudiant/mon-stage";
    }

    @GetMapping("/{stageId}")
    public String afficherStage(
            @PathVariable Long stageId,
            Authentication authentication,
            Model model) {
        var suivi = espaceEtudiantService.consulterSuivi(authentication.getName(), stageId);
        model.addAttribute("stage", suivi.stage());
        model.addAttribute("etapes", suivi.etapes());
        model.addAttribute("livrables", suivi.livrables());
        model.addAttribute("observations", suivi.observations());
        return "etudiant/stage-detail";
    }

    @PostMapping("/{stageId}/etapes/{etapeId}/declarer")
    public String declarerAvancement(
            @PathVariable Long stageId,
            @PathVariable Long etapeId,
            @RequestParam(required = false) String commentaire,
            Authentication authentication,
            RedirectAttributes flash) {
        try {
            espaceEtudiantService.declarerAvancement(authentication.getName(), stageId, etapeId, commentaire);
            flash.addFlashAttribute("succes", "Avancement déclaré.");
        } catch (BusinessConflictException | IllegalArgumentException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/mon-stage/" + stageId + "#progression";
    }

    @GetMapping("/{stageId}/livrables/nouveau")
    public String afficherFormulaireLivrable(
            @PathVariable Long stageId,
            Authentication authentication,
            Model model) {
        Stage stage = espaceEtudiantService.chercherStageAccessible(
                authentication.getName(),
                stageId);
        preparerFormulaireLivrable(stage, stageId, new LivrableForm(), model);
        return "etudiant/livrable-form";
    }

    @PostMapping("/{stageId}/livrables")
    public String soumettreLivrable(
            @PathVariable Long stageId,
            @Valid @ModelAttribute("livrableForm") LivrableForm form,
            BindingResult errors,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        String username = authentication.getName();

        if (errors.hasErrors()) {
            Stage stage = espaceEtudiantService.chercherStageAccessible(
                    username,
                    stageId);
            preparerFormulaireLivrable(stage, stageId, form, model);
            return "etudiant/livrable-form";
        }

        try {
            espaceEtudiantService.soumettreLivrable(username, stageId, toDonnees(form));
            redirectAttributes.addFlashAttribute(
                    "succes",
                    "Livrable déposé avec succès");
            return "redirect:/mon-stage/" + stageId;
        } catch (IllegalArgumentException ex) {
            Stage stage = espaceEtudiantService.chercherStageAccessible(
                    username,
                    stageId);
            preparerFormulaireLivrable(stage, stageId, form, model);
            errors.reject("business", ex.getMessage());
            return "etudiant/livrable-form";
        }
    }

    private void preparerFormulaireLivrable(
            Stage stage,
            Long stageId,
            LivrableForm form,
            Model model) {
        model.addAttribute("stage", stage);
        model.addAttribute("stageId", stageId);
        model.addAttribute("livrableForm", form);
    }

    private LivrableService.LivrableDonnees toDonnees(LivrableForm form) {
        return new LivrableService.LivrableDonnees(
                form.getTitre(),
                form.getDescription(),
                form.getLien());
    }
}
