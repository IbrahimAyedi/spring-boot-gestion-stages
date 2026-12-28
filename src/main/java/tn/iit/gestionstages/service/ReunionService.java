
package tn.iit.gestionstages.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Reunion;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.repository.ReunionRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Service
public class ReunionService {

    private final ReunionRepository reunionRepository;
    private final StageRepository stageRepository;
    private final MesStagesService mesStagesService;

    public ReunionService(
            ReunionRepository reunionRepository,
            StageRepository stageRepository,
            MesStagesService mesStagesService) {
        this.reunionRepository = reunionRepository;
        this.stageRepository = stageRepository;
        this.mesStagesService = mesStagesService;
    }

    // ===== LISTER LES REUNIONS D'UN STAGE =====

    @Transactional(readOnly = true)
    public List<Reunion> listerReunions(Long stageId) {
        chercherStage(stageId);

        return reunionRepository
                .findByStage_IdOrderByDateReunionDesc(stageId);
    }

    // ===== CHERCHER UNE REUNION =====

    @Transactional(readOnly = true)
    public Reunion chercherReunion(Long stageId, Long reunionId) {
        return reunionRepository.findByIdAndStage_Id(reunionId, stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Réunion introuvable pour ce stage"));
    }

    // ===== AJOUTER =====

    @Transactional
    public Reunion ajouterReunion(Authentication authentication, Long stageId, Reunion donnees) {
        Stage stage = mesStagesService.verrouillerStageSuivi(authentication, stageId);

        validerReunion(donnees);


        Reunion reunion = new Reunion();

        remplirReunion(reunion, donnees);
        reunion.setStage(stage);

        return reunionRepository.save(reunion);
    }

    // ===== MODIFIER =====

    @Transactional
    public Reunion modifierReunion(
            Authentication authentication,
            Long stageId,
            Long reunionId,
            Reunion donnees) {

        mesStagesService.verrouillerStageSuivi(authentication, stageId);
        Reunion existante = chercherReunionPourSuivi(authentication, stageId, reunionId);

        validerReunion(donnees);

        remplirReunion(existante, donnees);

        return reunionRepository.save(existante);
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerReunion(Authentication authentication, Long stageId, Long reunionId) {
        mesStagesService.verrouillerStageSuivi(authentication, stageId);

        Reunion reunion = chercherReunionPourSuivi(authentication, stageId, reunionId);

        reunionRepository.delete(reunion);
    }

    Reunion chercherReunionPourSuivi(Authentication authentication, Long stageId, Long reunionId) {
        try {
            return chercherReunion(stageId, reunionId);
        } catch (ResourceNotFoundException ex) {
            if (!mesStagesService.estAdministrateurDuSuivi(authentication, stageId)) {
                throw new AccessDeniedException("Cette réunion est inaccessible pour ce stage", ex);
            }
            throw ex;
        }
    }

    // ===== CHERCHER LE STAGE =====

    private Stage chercherStage(Long stageId) {

        return stageRepository.findById(stageId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Stage introuvable"
                    )
                );
    }

    // ===== COPIER LES INFORMATIONS =====

    private void remplirReunion(Reunion cible, Reunion source) {

        cible.setSujet(source.getSujet());
        cible.setDateReunion(source.getDateReunion());
        cible.setCompteRendu(source.getCompteRendu());
    }

    // ===== VALIDATION METIER =====

    private void validerReunion(Reunion reunion) {

        if (reunion == null
                || reunion.getSujet() == null
                || reunion.getSujet().isBlank()
                || reunion.getDateReunion() == null) {

            throw new IllegalArgumentException(
                "Sujet et date de réunion sont obligatoires"
            );
        }

        if (reunion.getSujet().length() > 255) {
            throw new IllegalArgumentException(
                "Le sujet de la réunion ne doit pas dépasser 255 caractères"
            );
        }

        if (reunion.getCompteRendu() != null
                && reunion.getCompteRendu().length() > 2000) {
            throw new IllegalArgumentException(
                "Le compte rendu ne doit pas dépasser 2000 caractères"
            );
        }
    }
}
