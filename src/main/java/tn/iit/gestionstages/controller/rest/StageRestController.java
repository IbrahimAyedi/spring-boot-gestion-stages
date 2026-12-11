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

import tn.iit.gestionstages.dto.StageRequest;
import tn.iit.gestionstages.dto.StageResponse;
import tn.iit.gestionstages.dto.StageResponse.EnseignantAffecte;
import tn.iit.gestionstages.dto.StageResponse.EntrepriseAffectee;
import tn.iit.gestionstages.dto.StageResponse.EtudiantAffecte;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.service.StageService;

@RestController
@RequestMapping("/api/stages")
public class StageRestController {

    private final StageService stageService;

    public StageRestController(StageService stageService) {
        this.stageService = stageService;
    }

    @GetMapping
    public List<StageResponse> listerStages() {
        return stageService.listerStages().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public StageResponse chercherStage(@PathVariable("id") Long id) {
        return stageService.chercherStage(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Stage introuvable"));
    }

    @PostMapping
    public ResponseEntity<StageResponse> ajouterStage(@Valid @RequestBody StageRequest request) {
        Stage stage = stageService.ajouterStage(toEntity(request),
                request.etudiantId(), request.enseignantId(), request.entrepriseId());
        return ResponseEntity.created(URI.create("/api/stages/" + stage.getId()))
                .body(toResponse(stage));
    }

    @PutMapping("/{id}")
    public StageResponse modifierStage(@PathVariable("id") Long id, @Valid @RequestBody StageRequest request) {
        return toResponse(stageService.modifierStage(id, toEntity(request),
                request.etudiantId(), request.enseignantId(), request.entrepriseId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerStage(@PathVariable("id") Long id) {
        stageService.supprimerStage(id);
        return ResponseEntity.noContent().build();
    }

    private Stage toEntity(StageRequest request) {
        Stage stage = new Stage();
        stage.setSujet(request.sujet());
        stage.setDateDebut(request.dateDebut());
        stage.setDateFin(request.dateFin());
        return stage;
    }

    private StageResponse toResponse(Stage stage) {
        Etudiant etudiant = stage.getEtudiant();
        Enseignant enseignant = stage.getEnseignant();
        Entreprise entreprise = stage.getEntreprise();
        return new StageResponse(stage.getId(), stage.getSujet(), stage.getDateDebut(), stage.getDateFin(),
                new EtudiantAffecte(etudiant.getId(), etudiant.getMatricule(), etudiant.getNom(), etudiant.getPrenom()),
                new EnseignantAffecte(enseignant.getId(), enseignant.getNom(), enseignant.getPrenom()),
                new EntrepriseAffectee(entreprise.getId(), entreprise.getNom()));
    }
}
