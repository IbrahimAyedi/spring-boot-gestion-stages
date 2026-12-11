package tn.iit.gestionstages.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.controller.mvc.form.LivrableForm;
import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@Service
public class EspaceEtudiantService {
    private final UtilisateurRepository utilisateurRepository;
    private final StageRepository stageRepository;
    private final LivrableService livrableService;
    private final EtapeStageService etapeStageService;
    private final ObservationService observationService;

    public EspaceEtudiantService(
            UtilisateurRepository utilisateurRepository,
            StageRepository stageRepository,
            LivrableService livrableService,
            EtapeStageService etapeStageService,
            ObservationService observationService) {
        this.utilisateurRepository = utilisateurRepository;
        this.stageRepository = stageRepository;
        this.livrableService = livrableService;
        this.etapeStageService = etapeStageService;
        this.observationService = observationService;
    }

    public record SuiviStage(
            Stage stage, List<EtapeStage> etapes, List<Livrable> livrables, List<Observation> observations) {
    }

    @Transactional(readOnly = true)
    public List<Stage> listerStages(String username) {
        Etudiant etudiant = etudiantAuthentifie(username);
        return stageRepository.findByEtudiant_IdOrderByDateDebutDesc(etudiant.getId());
    }

    @Transactional(readOnly = true)
    public Stage chercherStageAccessible(String username, Long stageId) {
        Etudiant etudiant = etudiantAuthentifie(username);
        if (stageId == null) {
            throw new AccessDeniedException("Identifiant du stage invalide");
        }

        return stageRepository.findByIdAndEtudiant_Id(stageId, etudiant.getId())
                .orElseThrow(() -> new AccessDeniedException(
                        "Accès interdit : ce stage ne vous appartient pas"));
    }

    @Transactional(readOnly = true)
    public void verifierAccesStageEtudiant(String username, Long stageId) {
        Long etudiantId = etudiantAuthentifie(username).getId();
        if (!stageRepository.existsByIdAndEtudiant_Id(stageId, etudiantId)) {
            throw new AccessDeniedException("Ce stage ne vous appartient pas");
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SuiviStage consulterSuivi(String username, Long stageId) {
        Stage stage = chercherStageAccessible(username, stageId);
        return new SuiviStage(stage, etapeStageService.listerEtapes(stageId),
                livrableService.listerLivrables(stageId), observationService.listerObservations(stageId));
    }

    @Transactional
    public Livrable soumettreLivrable(
            String username,
            Long stageId,
            LivrableForm form) {
        verrouillerStageEtudiant(username, stageId);
        return livrableService.ajouterLivrable(stageId, form);
    }

    @Transactional
    public EtapeStage declarerAvancement(String username, Long stageId, Long etapeId, String commentaire) {
        verrouillerStageEtudiant(username, stageId);
        return etapeStageService.declarerAvancement(stageId, etapeId, commentaire);
    }

    private void verrouillerStageEtudiant(String username, Long stageId) {
        Long etudiantId = etudiantAuthentifie(username).getId();
        stageRepository.verrouillerStageEtudiant(stageId, etudiantId)
                .orElseThrow(() -> new AccessDeniedException("Ce stage ne vous appartient pas"));
    }

    private Etudiant etudiantAuthentifie(String username) {
        Utilisateur utilisateur = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Utilisateur non autorisé"));

        Etudiant etudiant = utilisateur.getEtudiant();
        if (!utilisateur.isActif()
                || utilisateur.getRole() != RoleUtilisateur.ETUDIANT
                || etudiant == null
                || etudiant.getId() == null) {
            throw new AccessDeniedException("Accès réservé aux étudiants actifs");
        }

        return etudiant;
    }
}
