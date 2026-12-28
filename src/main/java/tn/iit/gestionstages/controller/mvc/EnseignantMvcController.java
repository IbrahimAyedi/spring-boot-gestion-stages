
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.EnseignantForm;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.service.CompteService;
import tn.iit.gestionstages.service.EnseignantService;

import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Controller
@RequestMapping("/enseignants")
public class EnseignantMvcController {

    private final CompteService comptes;
    private final EnseignantService enseignantService;

    public EnseignantMvcController(
            EnseignantService enseignantService, CompteService comptes) {
        this.comptes = comptes;
        this.enseignantService = enseignantService;
    }

    // ===== AFFICHER LA LISTE =====

    @GetMapping
    public String liste(Model model) {

        model.addAttribute(
            "enseignants",
            enseignantService.listerEnseignants()
        );

        return "enseignants/list";
    }

    // ===== FORMULAIRE AJOUT =====

    @GetMapping("/nouveau")
    public String formulaireAjout(Model model) {

        model.addAttribute(
            "enseignantForm",
            new EnseignantForm()
        );

        return "enseignants/form";
    }

    // ===== AJOUTER =====

    @PostMapping
    public String ajouter(
            @Valid @ModelAttribute("enseignantForm")
            EnseignantForm form,
            BindingResult errors,
            Model model,
            @RequestParam(required = false) String motDePasse,
            @RequestParam(required = false) String confirmationMotDePasse,
            RedirectAttributes redirectAttributes) {

        if (errors.hasErrors()) {
            return "enseignants/form";
        }

        try {
            comptes.ajouterEnseignant(toEntity(form), motDePasse, confirmationMotDePasse);

            redirectAttributes.addFlashAttribute(
                "succes",
                "Enseignant et compte utilisateur créés avec succès."
            );

            return "redirect:/enseignants";

        } catch (CompteService.SecretInvalide ex) {
            model.addAttribute("champSecret", ex.champ());
            model.addAttribute("erreurSecret", ex.getMessage());
        } catch (DuplicateResourceException | IllegalArgumentException ex) {
            errors.rejectValue("email", "business", ex.getMessage());
        }
        return "enseignants/form";
    }

    // ===== FORMULAIRE MODIFIER =====

    @GetMapping("/{id}/modifier")
    public String formulaireModification(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        var resultat =
            enseignantService.chercherEnseignant(id);

        if (resultat.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                "erreur",
                "Enseignant introuvable"
            );

            return "redirect:/enseignants";
        }

        model.addAttribute(
            "enseignantForm",
            toForm(resultat.get())
        );

        model.addAttribute("editId", id);

        return "enseignants/form";
    }

    // ===== ENREGISTRER MODIFICATION =====

    @PostMapping("/{id}/modifier")
    public String modifier(
            @PathVariable Long id,
            @Valid @ModelAttribute("enseignantForm")
            EnseignantForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes redirectAttributes) {

        model.addAttribute("editId", id);

        if (errors.hasErrors()) {
            return "enseignants/form";
        }

        try {
            comptes.modifierEnseignant(
                id,
                toEntity(form)
            );

            redirectAttributes.addFlashAttribute(
                "succes",
                "Enseignant modifié avec succès"
            );

            return "redirect:/enseignants";

        } catch (
            DuplicateResourceException |
            IllegalArgumentException ex
        ) {
            errors.reject("business", ex.getMessage());
            return "enseignants/form";

        } catch (ResourceNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                "erreur",
                ex.getMessage()
            );

            return "redirect:/enseignants";
        }
    }

    // ===== SUPPRIMER =====

    @PostMapping("/{id}/supprimer")
    public String supprimer(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean confirmer,
            RedirectAttributes redirectAttributes) {

        try {
            comptes.supprimerEnseignant(id, confirmer);

            redirectAttributes.addFlashAttribute(
                "succes",
                "Enseignant supprimé avec succès"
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

        return "redirect:/enseignants";
    }

    // ===== FORM -> ENTITY =====

    private Enseignant toEntity(EnseignantForm form) {

        Enseignant enseignant = new Enseignant();

        enseignant.setNom(form.getNom());
        enseignant.setPrenom(form.getPrenom());
        enseignant.setEmail(form.getEmail());
        enseignant.setSpecialite(form.getSpecialite());

        return enseignant;
    }

    // ===== ENTITY -> FORM =====

    private EnseignantForm toForm(Enseignant enseignant) {

        EnseignantForm form = new EnseignantForm();

        form.setNom(enseignant.getNom());
        form.setPrenom(enseignant.getPrenom());
        form.setEmail(enseignant.getEmail());
        form.setSpecialite(enseignant.getSpecialite());

        return form;
    }
}
