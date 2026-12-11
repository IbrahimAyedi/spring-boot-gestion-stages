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
import org.springframework.web.bind.annotation.RestController;

import tn.iit.gestionstages.dto.EntrepriseRequest;
import tn.iit.gestionstages.dto.EntrepriseResponse;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.service.EntrepriseService;

@RestController
@RequestMapping("/api/entreprises")
public class EntrepriseRestController {

    private final EntrepriseService entrepriseService;

    public EntrepriseRestController(
            EntrepriseService entrepriseService) {

        this.entrepriseService = entrepriseService;
    }

    // 1. GET - Liste des entreprises
    @GetMapping
    public List<EntrepriseResponse> listerEntreprises() {

        return entrepriseService.listerEntreprises()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // 2. GET - Entreprise par ID
    @GetMapping("/{id}")
    public EntrepriseResponse chercherEntreprise(
            @PathVariable("id") Long id) {

        Entreprise entreprise = entrepriseService
                .chercherEntreprise(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Entreprise introuvable avec l'ID : " + id
                    )
                );

        return toResponse(entreprise);
    }

    // 3. POST - Ajouter une entreprise
    @PostMapping
    public ResponseEntity<EntrepriseResponse> ajouterEntreprise(
            @Valid @RequestBody EntrepriseRequest request) {

        Entreprise entreprise = toEntity(request);

        Entreprise entrepriseEnregistree =
                entrepriseService.ajouterEntreprise(entreprise);

        URI location = URI.create(
                "/api/entreprises/" + entrepriseEnregistree.getId()
        );

        return ResponseEntity
                .created(location)
                .body(toResponse(entrepriseEnregistree));
    }

    // 4. PUT - Modifier une entreprise
    @PutMapping("/{id}")
    public ResponseEntity<EntrepriseResponse> modifierEntreprise(
            @PathVariable("id") Long id,
            @Valid @RequestBody EntrepriseRequest request) {

        Entreprise modifications = toEntity(request);

        Entreprise entrepriseModifiee =
                entrepriseService.modifierEntreprise(
                    id,
                    modifications
                );

        return ResponseEntity.ok(
                toResponse(entrepriseModifiee)
        );
    }

    // 5. DELETE - Supprimer une entreprise
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerEntreprise(
            @PathVariable("id") Long id) {

        entrepriseService.supprimerEntreprise(id);

        return ResponseEntity.noContent().build();
    }

    private Entreprise toEntity(EntrepriseRequest request) {

        Entreprise entreprise = new Entreprise();

        entreprise.setNom(request.nom());
        entreprise.setAdresse(request.adresse());
        entreprise.setEmail(request.email());
        entreprise.setTelephone(request.telephone());

        return entreprise;
    }

    private EntrepriseResponse toResponse(Entreprise entreprise) {

        return new EntrepriseResponse(
                entreprise.getId(),
                entreprise.getNom(),
                entreprise.getAdresse(),
                entreprise.getEmail(),
                entreprise.getTelephone()
        );
    }
}
