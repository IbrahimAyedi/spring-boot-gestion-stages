package tn.iit.gestionstages.controller.mvc;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.gestionstages.dto.CompteRequest;
import tn.iit.gestionstages.exception.*;
import tn.iit.gestionstages.service.*;

@Controller
@RequestMapping("/{groupe:etudiants|enseignants}/{id}/compte")
public class CompteMvcController {
    private final CompteService comptes;
    private final EtudiantService etudiants;
    private final EnseignantService enseignants;

    public CompteMvcController(CompteService comptes, EtudiantService etudiants, EnseignantService enseignants) {
        this.comptes = comptes;
        this.etudiants = etudiants;
        this.enseignants = enseignants;
    }

    @GetMapping
    public String afficher(@PathVariable String groupe, @PathVariable Long id, Model model) {
        Object fiche = groupe.equals("etudiants") ? etudiants.chercherEtudiant(id).orElse(null)
                : enseignants.chercherEnseignant(id).orElse(null);
        if (fiche == null) return "redirect:/" + groupe;
        model.addAttribute("fiche", fiche);
        model.addAttribute("groupe", groupe);
        return "compte";
    }

    @PostMapping
    public String gerer(@PathVariable String groupe, @PathVariable Long id, @RequestParam String action,
            @RequestParam(required = false) String email, @RequestParam(required = false) String motDePasse,
            @RequestParam(required = false) String confirmationMotDePasse, Model model, RedirectAttributes flash) {
        try {
            comptes.gerer(groupe, id, new CompteRequest(action, email, motDePasse, confirmationMotDePasse));
            flash.addFlashAttribute("succes", "Compte utilisateur mis à jour.");
            return "redirect:/" + groupe;
        } catch (BusinessConflictException | DuplicateResourceException | IllegalArgumentException |
                ResourceNotFoundException ex) {
            if (ex instanceof CompteService.SecretInvalide e) {
                model.addAttribute("champSecret", e.champ());
                model.addAttribute("erreurSecret", e.getMessage());
            } else {
                model.addAttribute("messageCompte", ex.getMessage());
            }
            model.addAttribute("emailSaisi", email);
            return afficher(groupe, id, model);
        }
    }
}
