
package tn.iit.gestionstages.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.repository.ObservationRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Service
public class ObservationService {

    private final ObservationRepository observationRepository;
    private final StageRepository stageRepository;

    public ObservationService(
            ObservationRepository observationRepository,
            StageRepository stageRepository) {

        this.observationRepository = observationRepository;
        this.stageRepository = stageRepository;
    }

    // ===== LISTER LES OBSERVATIONS =====

    @Transactional(readOnly = true)
    public List<Observation> listerObservations(Long stageId) {

        chercherStage(stageId);

        return observationRepository
                .findByStage_IdOrderByDateObservationDesc(stageId);
    }

    // ===== CHERCHER UNE OBSERVATION =====

    @Transactional(readOnly = true)
    public Observation chercherObservation(
            Long stageId,
            Long observationId) {

        Observation observation =
                observationRepository.findById(observationId)
                    .orElseThrow(() ->
                        new ResourceNotFoundException(
                            "Observation introuvable"
                        )
                    );

        if (!observation.getStage().getId().equals(stageId)) {
            throw new ResourceNotFoundException(
                "Cette observation n'appartient pas à ce stage"
            );
        }

        return observation;
    }

    // ===== AJOUTER =====

    @Transactional
    public Observation ajouterObservation(
            Long stageId,
            Observation donnees) {

        validerObservation(donnees);

        Stage stage = chercherStage(stageId);

        Observation observation = new Observation();

        remplirObservation(observation, donnees);
        observation.setStage(stage);

        return observationRepository.save(observation);
    }

    // ===== MODIFIER =====

    @Transactional
    public Observation modifierObservation(
            Long stageId,
            Long observationId,
            Observation donnees) {

        Observation existante =
                chercherObservation(stageId, observationId);

        validerObservation(donnees);

        remplirObservation(existante, donnees);

        return observationRepository.save(existante);
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerObservation(
            Long stageId,
            Long observationId) {

        Observation observation =
                chercherObservation(stageId, observationId);

        observationRepository.delete(observation);
    }

    // ===== VERIFIER LE STAGE =====

    private Stage chercherStage(Long stageId) {

        return stageRepository.findById(stageId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Stage introuvable"
                    )
                );
    }

    // ===== COPIER LES DONNEES =====

    private void remplirObservation(
            Observation cible,
            Observation source) {

        cible.setContenu(source.getContenu());
        cible.setRecommandation(source.getRecommandation());
        cible.setDateObservation(source.getDateObservation());
    }

    // ===== VALIDATION METIER =====

    private void validerObservation(Observation observation) {

        if (observation == null
                || observation.getContenu() == null
                || observation.getContenu().isBlank()
                || observation.getDateObservation() == null) {

            throw new IllegalArgumentException(
                "Le contenu et la date sont obligatoires"
            );
        }

        if (observation.getContenu().length() > 2000) {
            throw new IllegalArgumentException(
                "L'observation ne doit pas dépasser 2000 caractères"
            );
        }

        if (observation.getRecommandation() != null
                && observation.getRecommandation().length() > 2000) {

            throw new IllegalArgumentException(
                "La recommandation ne doit pas dépasser 2000 caractères"
            );
        }
    }
}
