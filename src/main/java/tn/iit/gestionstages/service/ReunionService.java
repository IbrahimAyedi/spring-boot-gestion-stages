
package tn.iit.gestionstages.service;

import java.util.List;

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

    public ReunionService(
            ReunionRepository reunionRepository,
            StageRepository stageRepository) {
        this.reunionRepository = reunionRepository;
        this.stageRepository = stageRepository;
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

        Reunion reunion = reunionRepository.findById(reunionId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Réunion introuvable"
                    )
                );

        if (!reunion.getStage().getId().equals(stageId)) {
            throw new ResourceNotFoundException(
                "Cette réunion n'appartient pas à ce stage"
            );
        }

        return reunion;
    }

    // ===== AJOUTER =====

    @Transactional
    public Reunion ajouterReunion(Long stageId, Reunion donnees) {

        validerReunion(donnees);

        Stage stage = chercherStage(stageId);

        Reunion reunion = new Reunion();

        remplirReunion(reunion, donnees);
        reunion.setStage(stage);

        return reunionRepository.save(reunion);
    }

    // ===== MODIFIER =====

    @Transactional
    public Reunion modifierReunion(
            Long stageId,
            Long reunionId,
            Reunion donnees) {

        Reunion existante = chercherReunion(stageId, reunionId);

        validerReunion(donnees);

        remplirReunion(existante, donnees);

        return reunionRepository.save(existante);
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerReunion(Long stageId, Long reunionId) {

        Reunion reunion = chercherReunion(stageId, reunionId);

        reunionRepository.delete(reunion);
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
    }
}
