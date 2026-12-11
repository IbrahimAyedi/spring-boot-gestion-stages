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

import tn.iit.gestionstages.dto.ObservationRequest;
import tn.iit.gestionstages.dto.ObservationResponse;
import tn.iit.gestionstages.service.ObservationService;
import tn.iit.gestionstages.service.SuiviStageService;

@RestController
public class ObservationRestController {

    private static final String OBSERVATIONS = "/api/stages/{stageId}/observations";

    private final SuiviStageService suivi;
    private final ObservationService observations;

    public ObservationRestController(SuiviStageService suivi, ObservationService observations) {
        this.suivi = suivi;
        this.observations = observations;
    }

    @GetMapping(OBSERVATIONS)
    public List<ObservationResponse> lister(@PathVariable Long stageId, Authentication utilisateur) {
        return suivi.listerObservations(utilisateur, stageId).stream().map(ObservationResponse::depuis).toList();
    }

    @GetMapping(OBSERVATIONS + "/{id}")
    public ObservationResponse chercher(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur) {
        return ObservationResponse.depuis(suivi.chercherObservation(utilisateur, stageId, id));
    }

    @PostMapping(OBSERVATIONS)
    public ResponseEntity<ObservationResponse> ajouter(@PathVariable Long stageId, Authentication utilisateur,
            @Valid @RequestBody ObservationRequest request) {
        var resultat = observations.ajouterObservation(utilisateur, stageId, request.versObservation());
        return ResponseEntity.created(URI.create("/api/stages/" + stageId + "/observations/" + resultat.getId()))
                .body(ObservationResponse.depuis(resultat));
    }

    @PutMapping(OBSERVATIONS + "/{id}")
    public ObservationResponse modifier(@PathVariable Long stageId, @PathVariable Long id,
            @Valid @RequestBody ObservationRequest request) {
        return ObservationResponse.depuis(observations.modifierObservation(stageId, id, request.versObservation()));
    }

    @DeleteMapping(OBSERVATIONS + "/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long stageId, @PathVariable Long id) {
        observations.supprimerObservation(stageId, id);
        return ResponseEntity.noContent().build();
    }
}
