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

import tn.iit.gestionstages.dto.LivrableRequest;
import tn.iit.gestionstages.dto.LivrableResponse;
import tn.iit.gestionstages.service.EspaceEtudiantService;
import tn.iit.gestionstages.service.LivrableService;
import tn.iit.gestionstages.service.SuiviStageService;

@RestController
public class LivrableRestController {

    private static final String LIVRABLES = "/api/stages/{stageId}/livrables";

    private final SuiviStageService suivi;
    private final LivrableService livrables;
    private final EspaceEtudiantService espaceEtudiant;

    public LivrableRestController(SuiviStageService suivi, LivrableService livrables,
            EspaceEtudiantService espaceEtudiant) {
        this.suivi = suivi;
        this.livrables = livrables;
        this.espaceEtudiant = espaceEtudiant;
    }

    @GetMapping(LIVRABLES)
    public List<LivrableResponse> lister(@PathVariable Long stageId, Authentication utilisateur) {
        return suivi.listerLivrables(utilisateur, stageId).stream().map(LivrableResponse::depuis).toList();
    }

    @GetMapping(LIVRABLES + "/{id}")
    public LivrableResponse chercher(@PathVariable Long stageId, @PathVariable Long id,
            Authentication utilisateur) {
        return LivrableResponse.depuis(suivi.chercherLivrable(utilisateur, stageId, id));
    }

    @PostMapping(LIVRABLES)
    public ResponseEntity<LivrableResponse> ajouter(@PathVariable Long stageId,
            @Valid @RequestBody LivrableRequest request) {
        var resultat = livrables.ajouterLivrable(stageId, request.versFormulaire());
        return ResponseEntity.created(URI.create("/api/stages/" + stageId + "/livrables/" + resultat.getId()))
                .body(LivrableResponse.depuis(resultat));
    }

    @PutMapping(LIVRABLES + "/{id}")
    public LivrableResponse modifier(@PathVariable Long stageId, @PathVariable Long id,
            @Valid @RequestBody LivrableRequest request) {
        return LivrableResponse.depuis(livrables.modifierLivrable(stageId, id, request.versFormulaire()));
    }

    @DeleteMapping(LIVRABLES + "/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long stageId, @PathVariable Long id) {
        livrables.supprimerLivrable(stageId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/etudiant/stages/{stageId}/livrables")
    public ResponseEntity<LivrableResponse> soumettre(@PathVariable Long stageId, Authentication utilisateur,
            @Valid @RequestBody LivrableRequest request) {
        var livrable = espaceEtudiant.soumettreLivrable(utilisateur.getName(), stageId, request.versFormulaire());
        return ResponseEntity.created(URI.create("/api/stages/" + stageId + "/livrables/" + livrable.getId()))
                .body(LivrableResponse.depuis(livrable));
    }
}
