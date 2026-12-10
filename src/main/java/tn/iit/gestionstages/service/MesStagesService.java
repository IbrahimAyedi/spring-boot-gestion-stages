
package tn.iit.gestionstages.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@Service
public class MesStagesService {

    // ===== DEPENDENCIES =====

    private final StageRepository stageRepository;
    private final UtilisateurRepository utilisateurRepository;

    // ===== CONSTRUCTOR =====

    public MesStagesService(
            StageRepository stageRepository,
            UtilisateurRepository utilisateurRepository) {

        this.stageRepository = stageRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    // ===== LISTE DES STAGES DE L'ENSEIGNANT =====

    @Transactional(readOnly = true)
    public List<Stage> getStagesEnseignant(String username) {

        Long enseignantId = getEnseignantId(username);

        return stageRepository
                .findByEnseignant_IdOrderByIdAsc(enseignantId);
    }

    @Transactional(readOnly = true)
    public Stage chercherStageEnseignant(String username, Long stageId) {
        Long enseignantId = getEnseignantId(username);
        return stageRepository.findByIdAndEnseignant_Id(stageId, enseignantId)
                .orElseThrow(() -> new AccessDeniedException("Ce stage ne vous est pas affecté"));
    }

    Stage verrouillerStageEnseignant(String username, Long stageId) {
        Long enseignantId = getEnseignantId(username);
        return stageRepository.verrouillerStageEnseignant(stageId, enseignantId)
                .orElseThrow(() -> new AccessDeniedException("Ce stage ne vous est pas affecté"));
    }

    Stage verrouillerStageSuivi(Authentication authentication, Long stageId) {
        if (estAdministrateurDuSuivi(authentication, stageId)) {
            return stageRepository.verrouillerStage(stageId)
                    .orElseThrow(() -> new ResourceNotFoundException("Stage introuvable"));
        }
        return verrouillerStageEnseignant(authentication.getName(), stageId);
    }

    // ===== VERIFIER SI UN STAGE APPARTIENT A L'ENSEIGNANT =====

    @Transactional(readOnly = true)
    public void verifierAccesStageEnseignant(
            String username,
            Long stageId) {

        Long enseignantId = getEnseignantId(username);

        boolean autorise = stageRepository
                .existsByIdAndEnseignant_Id(
                        stageId,
                        enseignantId
                );

        if (!autorise) {
            throw new AccessDeniedException(
                    "Accès interdit : ce stage ne vous appartient pas"
            );
        }
    }

    // ===== VERIFIER ACCES AU SUIVI DU STAGE =====
    // ADMIN : accès à tous les stages
    // ENSEIGNANT : accès uniquement à ses stages
    // ETUDIANT : accès refusé

    @Transactional(readOnly = true)
    public void verifierAccesSuiviStage(
            Authentication authentication,
            Long stageId) {
        if (!estAdministrateurDuSuivi(authentication, stageId)) {
            verifierAccesStageEnseignant(authentication.getName(), stageId);
        }
    }

    private boolean estAdministrateurDuSuivi(Authentication authentication, Long stageId) {
        // 1. Vérifier l'authentification

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentification requise"
            );
        }

        // 2. Vérifier l'identifiant du stage

        if (stageId == null) {

            throw new AccessDeniedException(
                    "Identifiant du stage invalide"
            );
        }

        // 3. Vérifier si l'utilisateur est ADMIN

        boolean estAdmin = authentication
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(
                                authority.getAuthority()
                        )
                );

        // ADMIN : accès autorisé

        if (estAdmin) {
            return true;
        }

        // 4. Vérifier si l'utilisateur est ENSEIGNANT

        boolean estEnseignant = authentication
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_ENSEIGNANT".equals(
                                authority.getAuthority()
                        )
                );

        if (!estEnseignant) {

            throw new AccessDeniedException(
                    "Accès réservé aux administrateurs et enseignants"
            );
        }

        return false;
    }

    // ===== RECUPERER L'ID DE L'ENSEIGNANT CONNECTE =====

    private Long getEnseignantId(String username) {

        // 1. Chercher l'utilisateur dans PostgreSQL

        Utilisateur utilisateur = utilisateurRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Utilisateur non autorisé"
                        )
                );

        // 2. Vérifier que le compte est actif
        // et possède le rôle ENSEIGNANT

        if (!utilisateur.isActif()
                || utilisateur.getRole()
                        != RoleUtilisateur.ENSEIGNANT) {

            throw new AccessDeniedException(
                    "Accès réservé aux enseignants actifs"
            );
        }

        // 3. Vérifier la liaison avec un enseignant

        if (utilisateur.getEnseignant() == null) {

            throw new AccessDeniedException(
                    "Aucun enseignant associé à ce compte"
            );
        }

        // 4. Retourner l'identifiant réel de l'enseignant

        return utilisateur.getEnseignant().getId();
    }
}
