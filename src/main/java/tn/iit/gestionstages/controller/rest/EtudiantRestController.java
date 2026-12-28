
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

import tn.iit.gestionstages.dto.EtudiantRequest;
import tn.iit.gestionstages.dto.EtudiantResponse;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.service.CompteService;
import tn.iit.gestionstages.service.EtudiantService;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantRestController {

    private final CompteService comptes;
    private final EtudiantService etudiantService;

    // Dependency Injection
    public EtudiantRestController(
            EtudiantService etudiantService, CompteService comptes) {
        this.comptes = comptes;

        this.etudiantService = etudiantService;
    }

    // =====================================
    // 1. GET - Liste des étudiants
    // GET /api/etudiants
    // =====================================
    @GetMapping
    public List<EtudiantResponse> listerEtudiants() {

        return etudiantService.listerEtudiants()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================
    // 2. GET - Étudiant par ID
    // GET /api/etudiants/{id}
    // =====================================
    @GetMapping("/{id}")
    public EtudiantResponse chercherEtudiant(
            @PathVariable("id") Long id) {

        Etudiant etudiant = etudiantService
                .chercherEtudiant(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Étudiant introuvable avec l'ID : " + id
                    )
                );

        return toResponse(etudiant);
    }

    // =====================================
    // 3. POST - Ajouter un étudiant
    // POST /api/etudiants
    // =====================================
    @PostMapping
    public ResponseEntity<EtudiantResponse> ajouterEtudiant(
            @Valid @RequestBody EtudiantRequest request) {

        Etudiant etudiant = toEntity(request);

        Etudiant etudiantEnregistre =
                comptes.ajouterEtudiant(etudiant, request.motDePasse(), request.confirmationMotDePasse());

        URI location = URI.create(
                "/api/etudiants/" + etudiantEnregistre.getId()
        );

        return ResponseEntity
                .created(location)
                .body(toResponse(etudiantEnregistre, true));
    }

    // =====================================
    // 4. PUT - Modifier un étudiant
    // PUT /api/etudiants/{id}
    // =====================================
    @PutMapping("/{id}")
    public ResponseEntity<EtudiantResponse> modifierEtudiant(
            @PathVariable("id") Long id,
            @Valid @RequestBody EtudiantRequest request) {

        Etudiant modifications = toEntity(request);

        Etudiant etudiantModifie =
                comptes.modifierEtudiant(
                    id,
                    modifications
                );

        return ResponseEntity.ok(
                toResponse(etudiantModifie)
        );
    }

    // =====================================
    // 5. DELETE - Supprimer un étudiant
    // DELETE /api/etudiants/{id}
    // =====================================
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerEtudiant(
            @PathVariable("id") Long id,
            @RequestParam(defaultValue = "false") boolean confirmer) {

        comptes.supprimerEtudiant(id, confirmer);

        return ResponseEntity.noContent().build();
    }

    // =====================================
    // Conversion DTO -> Entity
    // =====================================
    private Etudiant toEntity(EtudiantRequest request) {

        Etudiant etudiant = new Etudiant();

        etudiant.setMatricule(request.matricule());
        etudiant.setNom(request.nom());
        etudiant.setPrenom(request.prenom());
        etudiant.setEmail(request.email());
        etudiant.setFiliere(request.filiere());

        return etudiant;
    }

    // =====================================
    // Conversion Entity -> DTO
    // =====================================
    private EtudiantResponse toResponse(Etudiant etudiant) {

        return toResponse(etudiant, etudiant.getCompteActif());
    }

    private EtudiantResponse toResponse(Etudiant etudiant, Boolean actif) {
        return new EtudiantResponse(
                etudiant.getId(),
                etudiant.getMatricule(),
                etudiant.getNom(),
                etudiant.getPrenom(),
                etudiant.getEmail(),
                etudiant.getFiliere(), actif
        );
    }
}
