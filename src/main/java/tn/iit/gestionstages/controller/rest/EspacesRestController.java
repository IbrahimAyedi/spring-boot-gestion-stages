package tn.iit.gestionstages.controller.rest;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import tn.iit.gestionstages.dto.StageResponse;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.service.EspaceEtudiantService;
import tn.iit.gestionstages.service.MesStagesService;

@RestController
public class EspacesRestController {

    public record SessionResponse(String username, RoleUtilisateur role) {
    }

    private final MesStagesService mesStages;
    private final EspaceEtudiantService espaceEtudiant;

    public EspacesRestController(MesStagesService mesStages, EspaceEtudiantService espaceEtudiant) {
        this.mesStages = mesStages;
        this.espaceEtudiant = espaceEtudiant;
    }

    @GetMapping("/api/me")
    public ResponseEntity<SessionResponse> session(Authentication utilisateur) {
        RoleUtilisateur role = utilisateur.getAuthorities().stream()
                .map(autorite -> autorite.getAuthority())
                .filter(autorite -> autorite.startsWith("ROLE_"))
                .map(autorite -> RoleUtilisateur.valueOf(autorite.substring("ROLE_".length())))
                .findFirst().orElseThrow();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new SessionResponse(utilisateur.getName(), role));
    }

    @GetMapping("/api/enseignant/stages")
    public List<StageResponse> stagesEnseignant(Authentication utilisateur) {
        return mesStages.getStagesEnseignant(utilisateur.getName()).stream().map(StageResponse::depuis).toList();
    }

    @GetMapping("/api/enseignant/stages/{stageId}")
    public StageResponse stageEnseignant(Authentication utilisateur, @PathVariable Long stageId) {
        return StageResponse.depuis(mesStages.chercherStageEnseignant(utilisateur.getName(), stageId));
    }

    @GetMapping("/api/etudiant/stages")
    public List<StageResponse> stagesEtudiant(Authentication utilisateur) {
        return espaceEtudiant.listerStages(utilisateur.getName()).stream().map(StageResponse::depuis).toList();
    }

    @GetMapping("/api/etudiant/stages/{stageId}")
    public StageResponse stageEtudiant(Authentication utilisateur, @PathVariable Long stageId) {
        return StageResponse.depuis(espaceEtudiant.chercherStageAccessible(utilisateur.getName(), stageId));
    }
}
