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

import tn.iit.gestionstages.dto.ReunionRequest;
import tn.iit.gestionstages.dto.ReunionResponse;
import tn.iit.gestionstages.service.ReunionService;
import tn.iit.gestionstages.service.SuiviStageService;

@RestController
public class ReunionRestController {

    private static final String REUNIONS = "/api/stages/{stageId}/reunions";

    private final SuiviStageService suivi;
    private final ReunionService reunions;

    public ReunionRestController(SuiviStageService suivi, ReunionService reunions) {
        this.suivi = suivi;
        this.reunions = reunions;
    }

    @GetMapping(REUNIONS)
    public List<ReunionResponse> lister(@PathVariable Long stageId, Authentication utilisateur) {
        return suivi.listerReunions(utilisateur, stageId).stream().map(ReunionResponse::depuis).toList();
    }

    @GetMapping(REUNIONS + "/{id}")
    public ReunionResponse chercher(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur) {
        return ReunionResponse.depuis(suivi.chercherReunion(utilisateur, stageId, id));
    }

    @PostMapping(REUNIONS)
    public ResponseEntity<ReunionResponse> ajouter(@PathVariable Long stageId, Authentication utilisateur,
            @Valid @RequestBody ReunionRequest request) {
        var resultat = reunions.ajouterReunion(utilisateur, stageId, request.versReunion());
        return ResponseEntity.created(URI.create("/api/stages/" + stageId + "/reunions/" + resultat.getId()))
                .body(ReunionResponse.depuis(resultat));
    }

    @PutMapping(REUNIONS + "/{id}")
    public ReunionResponse modifier(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur, @Valid @RequestBody ReunionRequest request) {
        return ReunionResponse.depuis(reunions.modifierReunion(utilisateur, stageId, id, request.versReunion()));
    }

    @DeleteMapping(REUNIONS + "/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur) {
        reunions.supprimerReunion(utilisateur, stageId, id);
        return ResponseEntity.noContent().build();
    }
}
