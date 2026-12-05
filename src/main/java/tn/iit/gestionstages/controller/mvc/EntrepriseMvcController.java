
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.EntrepriseForm;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.service.EntrepriseService;

import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Controller
@RequestMapping("/entreprises")
public class EntrepriseMvcController {

    private final EntrepriseService entrepriseService;

    public EntrepriseMvcController(
            EntrepriseService entrepriseService) {
        this.entrepriseService = entrepriseService;
    }

    // ===== LISTER =====

    @GetMapping
    public String liste(Model model) {

        model.addAttribute(
            "entreprises",
            entrepriseService.listerEntreprises()
        );

        return "entreprises/list";
    }

    // ===== FORMULAIRE AJOUT =====

    @GetMapping("/nouveau")
    public String formulaireAjout(Model model) {

        model.addAttribute(
            "entrepriseForm",
            new EntrepriseForm()
        );

        return "entreprises/form";
    }

    // ===== AJOUTER =====

    @PostMapping
    public String ajouter(
            @Valid @ModelAttribute("entrepriseForm")
            EntrepriseForm form,
            BindingResult errors,
            RedirectAttributes redirectAttributes) {

        if (errors.hasErrors()) {
            return "entreprises/form";
        }

        try {
            entrepriseService.ajouterEntreprise(
                toEntity(form)
            );

            redirectAttributes.addFlashAttribute(
                "succes",
                "Entreprise ajoutée avec succès"
            );

            return "redirect:/entreprises";

        } catch (IllegalArgumentException ex) {

            errors.reject("business", ex.getMessage());
            return "entreprises/form";
        }
    }

    // ===== FORMULAIRE MODIFIER =====

    @GetMapping("/{id}/modifier")
    public String formulaireModification(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        var resultat =
                entrepriseService.chercherEntreprise(id);

        if (resultat.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                "erreur",
                "Entreprise introuvable"
            );

            return "redirect:/entreprises";
        }

        model.addAttribute(
            "entrepriseForm",
            toForm(resultat.get())
        );

        model.addAttribute("editId", id);

        return "entreprises/form";
    }

    // ===== MODIFIER =====

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long id,
            @Valid @ModelAttribute("entrepriseForm")
            EntrepriseForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes redirectAttributes) {

        model.addAttribute("editId", id);

        if (errors.hasErrors()) {
            return "entreprises/form";
        }

        try {
            entrepriseService.modifierEntreprise(
                id,
                toEntity(form)
            );

            redirectAttributes.addFlashAttribute(
                "succes",
                "Entreprise modifiée avec succès"
            );

            return "redirect:/entreprises";

        } catch (IllegalArgumentException ex) {

            errors.reject("business", ex.getMessage());
            return "entreprises/form";

        } catch (ResourceNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );

            return "redirect:/entreprises";
        }
    }

    // ===== SUPPRIMER =====

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            entrepriseService.supprimerEntreprise(id);

            redirectAttributes.addFlashAttribute(
                "succes",
                "Entreprise supprimée avec succès"
            );

        } catch (
            BusinessConflictException |
            ResourceNotFoundException ex
        ) {

            redirectAttributes.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );
        }

        return "redirect:/entreprises";
    }

    // ===== FORM -> ENTITE =====

    private Entreprise toEntity(EntrepriseForm form) {

        Entreprise entreprise = new Entreprise();

        entreprise.setNom(form.getNom());
        entreprise.setAdresse(form.getAdresse());
        entreprise.setEmail(form.getEmail());
        entreprise.setTelephone(form.getTelephone());

        return entreprise;
    }

    // ===== ENTITE -> FORM =====

    private EntrepriseForm toForm(Entreprise entreprise) {

        EntrepriseForm form = new EntrepriseForm();

        form.setNom(entreprise.getNom());
        form.setAdresse(entreprise.getAdresse());
        form.setEmail(entreprise.getEmail());
        form.setTelephone(entreprise.getTelephone());

        return form;
    }
}
