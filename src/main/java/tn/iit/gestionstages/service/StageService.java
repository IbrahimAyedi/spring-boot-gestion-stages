
package tn.iit.gestionstages.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Entreprise;

import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.EntrepriseRepository;
import tn.iit.gestionstages.repository.ReunionRepository;
import tn.iit.gestionstages.repository.ObservationRepository;
import tn.iit.gestionstages.repository.EtapeStageRepository;
import tn.iit.gestionstages.repository.LivrableRepository;

import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.BusinessConflictException;

@Service
public class StageService {

    private final StageRepository stageRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;

    private final ReunionRepository reunionRepository;
    private final ObservationRepository observationRepository;
    private final EtapeStageRepository etapeStageRepository;
    private final LivrableRepository livrableRepository;

    public StageService(
            StageRepository stageRepository,
            EtudiantRepository etudiantRepository,
            EnseignantRepository enseignantRepository,
            EntrepriseRepository entrepriseRepository,
            ReunionRepository reunionRepository,
            ObservationRepository observationRepository,
            EtapeStageRepository etapeStageRepository,
            LivrableRepository livrableRepository) {

        this.stageRepository = stageRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.reunionRepository = reunionRepository;
        this.observationRepository = observationRepository;
        this.etapeStageRepository = etapeStageRepository;
        this.livrableRepository = livrableRepository;
    }

    // ===== LISTER LES STAGES =====

    @Transactional(readOnly = true)
    public List<Stage> listerStages() {

        return stageRepository.findAllByOrderByDateDebutDesc();
    }

    // ===== CHERCHER UN STAGE =====

    @Transactional(readOnly = true)
    public Optional<Stage> chercherStage(Long id) {

        return stageRepository.findAvecRelationsById(id);
    }

    // ===== AJOUTER UN STAGE =====

    @Transactional
    public Stage ajouterStage(
            Stage donnees,
            Long etudiantId,
            Long enseignantId,
            Long entrepriseId) {

        validerStage(donnees);

        Stage stage = new Stage();

        remplirStage(stage, donnees);

        affecterRelations(
            stage,
            etudiantId,
            enseignantId,
            entrepriseId
        );

        return enregistrerStage(stage);
    }

    // ===== MODIFIER UN STAGE =====

    @Transactional
    public Stage modifierStage(
            Long id,
            Stage donnees,
            Long etudiantId,
            Long enseignantId,
            Long entrepriseId) {

        Stage existant = verrouillerStage(id);

        validerStage(donnees);

        if (etudiantId != null && !etudiantId.equals(existant.getEtudiant().getId()) && possedeSuivi(id)) {
            throw new BusinessConflictException(
                    "Impossible de changer l'étudiant d'un stage comportant déjà un suivi pédagogique.");
        }

        remplirStage(existant, donnees);

        affecterRelations(
            existant,
            etudiantId,
            enseignantId,
            entrepriseId
        );

        return enregistrerStage(existant);
    }

    // ===== SUPPRIMER UN STAGE =====

    @Transactional
    public void supprimerStage(Long id) {

        Stage stage = verrouillerStage(id);

        if (possedeSuivi(id)) {
            throw stageAvecSuivi();
        }

        try {
            stageRepository.delete(stage);
            stageRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (estViolationDeCleEtrangere(ex)) {
                throw stageAvecSuivi();
            }
            throw ex;
        }
    }

    private boolean possedeSuivi(Long id) {
        return !reunionRepository.findByStage_IdOrderByDateReunionDesc(id).isEmpty()
                || !observationRepository.findByStage_IdOrderByDateObservationDesc(id).isEmpty()
                || !etapeStageRepository.findByStage_IdOrderByOrdreAsc(id).isEmpty()
                || !livrableRepository.findByStage_IdOrderByDateDepotDesc(id).isEmpty();
    }

    private Stage verrouillerStage(Long id) {
        return stageRepository.verrouillerStage(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stage introuvable"));
    }

    private Stage enregistrerStage(Stage stage) {
        try {
            return stageRepository.saveAndFlush(stage);
        } catch (DataIntegrityViolationException ex) {
            if (estViolationDeCleEtrangere(ex)) {
                throw new BusinessConflictException(
                        "Une ressource de l'affectation a été supprimée entre-temps");
            }
            throw ex;
        }
    }

    private BusinessConflictException stageAvecSuivi() {
        return new BusinessConflictException(
                "Impossible de supprimer ce stage : il possède des éléments de suivi");
    }

    private boolean estViolationDeCleEtrangere(DataIntegrityViolationException ex) {
        return ex.getMostSpecificCause() instanceof SQLException cause
                && "23503".equals(cause.getSQLState());
    }

    // ===== COPIER LES INFORMATIONS =====

    private void remplirStage(
            Stage stage,
            Stage donnees) {

        stage.setSujet(donnees.getSujet());
        stage.setDateDebut(donnees.getDateDebut());
        stage.setDateFin(donnees.getDateFin());
    }

    // ===== AFFECTER LES RELATIONS =====

    private void affecterRelations(
            Stage stage,
            Long etudiantId,
            Long enseignantId,
            Long entrepriseId) {

        if (etudiantId == null
                || enseignantId == null
                || entrepriseId == null) {

            throw new IllegalArgumentException(
                "Étudiant, enseignant et entreprise "
                + "sont obligatoires"
            );
        }

        Etudiant etudiant =
            etudiantRepository.findById(etudiantId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Étudiant introuvable"
                    )
                );

        Enseignant enseignant =
            enseignantRepository.findById(enseignantId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Enseignant introuvable"
                    )
                );

        Entreprise entreprise =
            entrepriseRepository.findById(entrepriseId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Entreprise introuvable"
                    )
                );

        stage.setEtudiant(etudiant);
        stage.setEnseignant(enseignant);
        stage.setEntreprise(entreprise);
    }

    // ===== VALIDATION METIER =====

    private void validerStage(Stage stage) {

        if (stage == null
                || stage.getSujet() == null
                || stage.getSujet().isBlank()
                || stage.getDateDebut() == null
                || stage.getDateFin() == null) {

            throw new IllegalArgumentException(
                "Sujet et dates sont obligatoires"
            );
        }

        if (stage.getDateFin()
                .isBefore(stage.getDateDebut())) {

            throw new IllegalArgumentException(
                "La date de fin doit être "
                + "postérieure ou égale à la date de début"
            );
        }
    }
}
