package tn.iit.gestionstages.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.controller.mvc.form.LivrableForm;
import tn.iit.gestionstages.entity.Livrable;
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

    public EspaceEtudiantService(
            UtilisateurRepository utilisateurRepository,
            StageRepository stageRepository,
            LivrableService livrableService) {
        this.utilisateurRepository = utilisateurRepository;
        this.stageRepository = stageRepository;
        this.livrableService = livrableService;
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

    @Transactional
    public Livrable soumettreLivrable(
            String username,
            Long stageId,
            LivrableForm form) {
        chercherStageAccessible(username, stageId);
        return livrableService.ajouterLivrable(stageId, form);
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
