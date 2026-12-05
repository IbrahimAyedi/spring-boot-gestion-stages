
package tn.iit.gestionstages.controller.mvc;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tn.iit.gestionstages.controller.mvc.form.EtudiantForm;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.service.EtudiantService;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

import tn.iit.gestionstages.exception.BusinessConflictException;
@Controller
@RequestMapping("/etudiants")
public class EtudiantMvcController {

    private final EtudiantService etudiantService;

    public EtudiantMvcController(EtudiantService etudiantService) {
        this.etudiantService = etudiantService;
    }

    // LISTE DES ETUDIANTS
    @GetMapping
    public String afficherEtudiants(Model model) {
        model.addAttribute(
            "etudiants",
            etudiantService.listerEtudiants()
        );

        return "etudiants/list";
    }

    // FORMULAIRE AJOUT
    @GetMapping("/nouveau")
    public String formulaireAjout(Model model) {
        model.addAttribute("etudiantForm", new EtudiantForm());
        return "etudiants/form";
    }

    // ENREGISTRER NOUVEL ETUDIANT
    @PostMapping
    public String ajouterEtudiant(
            @Valid @ModelAttribute("etudiantForm") EtudiantForm form,
            BindingResult errors,
            RedirectAttributes redirectAttributes) {

        if (errors.hasErrors()) {
            return "etudiants/form";
        }

        try {
            etudiantService.ajouterEtudiant(toEntity(form));

            redirectAttributes.addFlashAttribute(
                "succes",
                "Étudiant ajouté avec succès"
            );

            return "redirect:/etudiants";

        } catch (DuplicateResourceException | IllegalArgumentException ex) {
            errors.reject("business", ex.getMessage());
            return "etudiants/form";
        }
    }

    // FORMULAIRE MODIFICATION
    @GetMapping("/{id}/modifier")
    public String formulaireModification(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        var resultat = etudiantService.chercherEtudiant(id);

        if (resultat.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                "erreur", "Étudiant introuvable"
            );
            return "redirect:/etudiants";
        }

        Etudiant etudiant = resultat.get();

        model.addAttribute("etudiantForm", toForm(etudiant));
        model.addAttribute("editId", id);

        return "etudiants/form";
    }

    // ENREGISTRER MODIFICATION
    @PostMapping("/{id}/modifier")
    public String modifierEtudiant(
            @PathVariable Long id,
            @Valid @ModelAttribute("etudiantForm") EtudiantForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes redirectAttributes) {

        model.addAttribute("editId", id);

        if (errors.hasErrors()) {
            return "etudiants/form";
        }

        try {
            etudiantService.modifierEtudiant(id, toEntity(form));

            redirectAttributes.addFlashAttribute(
                "succes",
                "Étudiant modifié avec succès"
            );

            return "redirect:/etudiants";

        } catch (DuplicateResourceException | IllegalArgumentException ex) {
            errors.reject("business", ex.getMessage());
            return "etudiants/form";

        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute(
                "erreur", ex.getMessage()
            );
            return "redirect:/etudiants";
        }
    }

    // SUPPRIMER ETUDIANT

@PostMapping("/{id}/supprimer")
public String supprimerEtudiant(
        @PathVariable Long id,
        RedirectAttributes redirectAttributes) {

    try {
        etudiantService.supprimerEtudiant(id);

        redirectAttributes.addFlashAttribute(
            "succes",
            "Étudiant supprimé avec succès"
        );

    } catch (BusinessConflictException | ResourceNotFoundException ex) {

        redirectAttributes.addFlashAttribute(
            "erreur",
            ex.getMessage()
        );
    }

    return "redirect:/etudiants";
}

    // CONVERSION FORMULAIRE -> ENTITE
    private Etudiant toEntity(EtudiantForm form) {
        Etudiant etudiant = new Etudiant();

        etudiant.setMatricule(form.getMatricule());
        etudiant.setNom(form.getNom());
        etudiant.setPrenom(form.getPrenom());
        etudiant.setEmail(form.getEmail());
        etudiant.setFiliere(form.getFiliere());

        return etudiant;
    }

    // CONVERSION ENTITE -> FORMULAIRE
    private EtudiantForm toForm(Etudiant etudiant) {
        EtudiantForm form = new EtudiantForm();

        form.setMatricule(etudiant.getMatricule());
        form.setNom(etudiant.getNom());
        form.setPrenom(etudiant.getPrenom());
        form.setEmail(etudiant.getEmail());
        form.setFiliere(etudiant.getFiliere());

        return form;
    }
}
