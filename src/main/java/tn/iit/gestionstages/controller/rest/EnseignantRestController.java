package tn.iit.gestionstages.controller.rest;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tn.iit.gestionstages.dto.EnseignantRequest;
import tn.iit.gestionstages.dto.EnseignantResponse;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.service.CompteService;
import tn.iit.gestionstages.service.EnseignantService;

@RestController
@RequestMapping("/api/enseignants")
public class EnseignantRestController {

    private final CompteService comptes;
    private final EnseignantService enseignantService;

    public EnseignantRestController(
            EnseignantService enseignantService, CompteService comptes) {
        this.comptes = comptes;

        this.enseignantService = enseignantService;
    }

    // 1. GET - Liste des enseignants
    @GetMapping
    public List<EnseignantResponse> listerEnseignants() {

        return enseignantService.listerEnseignants()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // 2. GET - Enseignant par ID
    @GetMapping("/{id}")
    public EnseignantResponse chercherEnseignant(
            @PathVariable("id") Long id) {

        Enseignant enseignant = enseignantService
                .chercherEnseignant(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Enseignant introuvable avec l'ID : " + id
                    )
                );

        return toResponse(enseignant);
    }

    // 3. POST - Ajouter un enseignant
    @PostMapping
    public ResponseEntity<EnseignantResponse> ajouterEnseignant(
            @Valid @RequestBody EnseignantRequest request) {

        Enseignant enseignant = toEntity(request);

        Enseignant enseignantEnregistre =
                comptes.ajouterEnseignant(enseignant, request.motDePasse(), request.confirmationMotDePasse());

        URI location = URI.create(
                "/api/enseignants/" + enseignantEnregistre.getId()
        );

        return ResponseEntity
                .created(location)
                .body(toResponse(enseignantEnregistre, true));
    }

    // 4. PUT - Modifier un enseignant
    @PutMapping("/{id}")
    public ResponseEntity<EnseignantResponse> modifierEnseignant(
            @PathVariable("id") Long id,
            @Valid @RequestBody EnseignantRequest request) {

        Enseignant modifications = toEntity(request);

        Enseignant enseignantModifie =
                comptes.modifierEnseignant(
                    id,
                    modifications
                );

        return ResponseEntity.ok(
                toResponse(enseignantModifie)
        );
    }

    // 5. DELETE - Supprimer un enseignant
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerEnseignant(
            @PathVariable("id") Long id,
            @RequestParam(defaultValue = "false") boolean confirmer) {

        comptes.supprimerEnseignant(id, confirmer);

        return ResponseEntity.noContent().build();
    }

    private Enseignant toEntity(EnseignantRequest request) {

        Enseignant enseignant = new Enseignant();

        enseignant.setNom(request.nom());
        enseignant.setPrenom(request.prenom());
        enseignant.setEmail(request.email());
        enseignant.setSpecialite(request.specialite());

        return enseignant;
    }

    private EnseignantResponse toResponse(Enseignant enseignant) {

        return toResponse(enseignant, enseignant.getCompteActif());
    }

    private EnseignantResponse toResponse(Enseignant enseignant, Boolean actif) {
        return new EnseignantResponse(
                enseignant.getId(),
                enseignant.getNom(),
                enseignant.getPrenom(),
                enseignant.getEmail(),
                enseignant.getSpecialite(), actif
        );
    }
}
