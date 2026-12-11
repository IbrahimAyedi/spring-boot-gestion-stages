package tn.iit.gestionstages.controller.rest;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import tn.iit.gestionstages.dto.AvancementRequest;
import tn.iit.gestionstages.dto.EtapeStageRequest;
import tn.iit.gestionstages.dto.EtapeStageResponse;
import tn.iit.gestionstages.service.EspaceEtudiantService;
import tn.iit.gestionstages.service.EtapeStageService;
import tn.iit.gestionstages.service.SuiviStageService;

@RestController
public class EtapeStageRestController {

    private static final String ETAPES = "/api/stages/{stageId}/etapes";

    private final SuiviStageService suivi;
    private final EtapeStageService etapes;
    private final EspaceEtudiantService espaceEtudiant;

    public EtapeStageRestController(SuiviStageService suivi, EtapeStageService etapes,
            EspaceEtudiantService espaceEtudiant) {
        this.suivi = suivi;
        this.etapes = etapes;
        this.espaceEtudiant = espaceEtudiant;
    }

    @GetMapping(ETAPES)
    public List<EtapeStageResponse> lister(@PathVariable Long stageId, Authentication utilisateur) {
        return suivi.listerEtapes(utilisateur, stageId).stream().map(EtapeStageResponse::depuis).toList();
    }

    @GetMapping(ETAPES + "/{id}")
    public EtapeStageResponse chercher(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur) {
        return EtapeStageResponse.depuis(suivi.chercherEtape(utilisateur, stageId, id));
    }

    @PostMapping(ETAPES)
    public ResponseEntity<EtapeStageResponse> ajouter(@PathVariable Long stageId,
            @Valid @RequestBody EtapeStageRequest request) {
        var resultat = etapes.ajouterEtape(stageId, request.versFormulaire());
        return ResponseEntity.created(URI.create("/api/stages/" + stageId + "/etapes/" + resultat.getId()))
                .body(EtapeStageResponse.depuis(resultat));
    }

    @PutMapping(ETAPES + "/{id}")
    public EtapeStageResponse modifier(@PathVariable Long stageId, @PathVariable Long id,
            @Valid @RequestBody EtapeStageRequest request) {
        return EtapeStageResponse.depuis(etapes.modifierDefinitionEtape(stageId, id, request.versFormulaire()));
    }

    @DeleteMapping(ETAPES + "/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long stageId, @PathVariable Long id) {
        etapes.supprimerEtape(stageId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/etudiant/stages/{stageId}/etapes/{id}/declarer")
    public EtapeStageResponse declarer(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur, @Valid @RequestBody AvancementRequest request) {
        return EtapeStageResponse.depuis(espaceEtudiant.declarerAvancement(
                utilisateur.getName(), stageId, id, request.commentaire()));
    }

    @PostMapping("/api/enseignant/stages/{stageId}/etapes/{id}/valider")
    public EtapeStageResponse valider(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur) {
        return EtapeStageResponse.depuis(etapes.validerEtape(utilisateur.getName(), stageId, id));
    }
}
