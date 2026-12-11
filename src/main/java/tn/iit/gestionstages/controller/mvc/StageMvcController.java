
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.StageForm;
import tn.iit.gestionstages.entity.Stage;

import tn.iit.gestionstages.service.StageService;
import tn.iit.gestionstages.service.EtudiantService;
import tn.iit.gestionstages.service.EnseignantService;
import tn.iit.gestionstages.service.EntrepriseService;

import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.BusinessConflictException;

@Controller
@RequestMapping("/stages")
public class StageMvcController {

    private final StageService stageService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;

    public StageMvcController(
            StageService stageService,
            EtudiantService etudiantService,
            EnseignantService enseignantService,
            EntrepriseService entrepriseService) {

        this.stageService = stageService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
    }

    // ===== AFFICHER LA LISTE =====

    @GetMapping
    public String liste(Model model) {

        model.addAttribute(
            "stages",
            stageService.listerStages()
        );

        return "stages/list";
    }

    // ===== FORMULAIRE AJOUT =====

    @GetMapping("/nouveau")
    public String formulaireAjout(Model model) {

        model.addAttribute("stageForm", new StageForm());

        chargerListes(model);

        return "stages/form";
    }

    // ===== AJOUTER =====

    @PostMapping
    public String ajouter(
            @Valid @ModelAttribute("stageForm") StageForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (errors.hasErrors()) {
            chargerListes(model);
            return "stages/form";
        }

        try {
            stageService.ajouterStage(
                toEntity(form),
                form.getEtudiantId(),
                form.getEnseignantId(),
                form.getEntrepriseId()
            );

            redirectAttributes.addFlashAttribute(
                "succes",
                "Stage ajouté avec succès"
            );

            return "redirect:/stages";

        } catch (IllegalArgumentException | BusinessConflictException |
                 ResourceNotFoundException ex) {

            errors.reject("business", ex.getMessage());
            chargerListes(model);

            return "stages/form";
        }
    }

    // ===== FORMULAIRE MODIFICATION =====

    @GetMapping("/{id}/modifier")
    public String formulaireModification(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        var resultat = stageService.chercherStage(id);

        if (resultat.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                "erreur",
                "Stage introuvable"
            );

            return "redirect:/stages";
        }

        model.addAttribute(
            "stageForm",
            toForm(resultat.get())
        );

        model.addAttribute("editId", id);

        chargerListes(model);

        return "stages/form";
    }

    // ===== ENREGISTRER MODIFICATION =====

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long id,
            @Valid @ModelAttribute("stageForm") StageForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes redirectAttributes) {

        model.addAttribute("editId", id);

        if (errors.hasErrors()) {
            chargerListes(model);
            return "stages/form";
        }

        try {
            stageService.modifierStage(
                id,
                toEntity(form),
                form.getEtudiantId(),
                form.getEnseignantId(),
                form.getEntrepriseId()
            );

            redirectAttributes.addFlashAttribute(
                "succes",
                "Stage modifié avec succès"
            );

            return "redirect:/stages";

        } catch (IllegalArgumentException | BusinessConflictException ex) {

            errors.reject("business", ex.getMessage());
            chargerListes(model);

            return "stages/form";

        } catch (ResourceNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );

            return "redirect:/stages";
        }
    }

    // ===== SUPPRIMER =====

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            stageService.supprimerStage(id);

            redirectAttributes.addFlashAttribute(
                "succes",
                "Stage supprimé avec succès"
            );

        } catch (BusinessConflictException |
                 ResourceNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );
        }

        return "redirect:/stages";
    }

    // ===== CHARGER LES OPTIONS DES SELECT =====

    private void chargerListes(Model model) {

        model.addAttribute(
            "etudiants",
            etudiantService.listerEtudiants()
        );

        model.addAttribute(
            "enseignants",
            enseignantService.listerEnseignants()
        );

        model.addAttribute(
            "entreprises",
            entrepriseService.listerEntreprises()
        );
    }

    // ===== FORMULAIRE VERS ENTITY =====

    private Stage toEntity(StageForm form) {

        Stage stage = new Stage();

        stage.setSujet(form.getSujet());
        stage.setDateDebut(form.getDateDebut());
        stage.setDateFin(form.getDateFin());

        return stage;
    }

    // ===== ENTITY VERS FORMULAIRE =====

    private StageForm toForm(Stage stage) {

        StageForm form = new StageForm();

        form.setSujet(stage.getSujet());
        form.setDateDebut(stage.getDateDebut());
        form.setDateFin(stage.getDateFin());

        form.setEtudiantId(
            stage.getEtudiant().getId()
        );

        form.setEnseignantId(
            stage.getEnseignant().getId()
        );

        form.setEntrepriseId(
            stage.getEntreprise().getId()
        );

        return form;
    }
}
