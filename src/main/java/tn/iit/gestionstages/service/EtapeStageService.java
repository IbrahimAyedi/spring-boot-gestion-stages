
package tn.iit.gestionstages.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.EtapeStage.StatutEtape;
import tn.iit.gestionstages.entity.Stage;

import tn.iit.gestionstages.repository.EtapeStageRepository;
import tn.iit.gestionstages.repository.StageRepository;

import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.BusinessConflictException;

@Service
public class EtapeStageService {

    public record EtapeStageDonnees(String titre, String description, Integer ordre) {
    }

    private final EtapeStageRepository etapeRepository;
    private final StageRepository stageRepository;
    private final MesStagesService mesStagesService;

    public EtapeStageService(
            EtapeStageRepository etapeRepository,
            StageRepository stageRepository,
            MesStagesService mesStagesService) {

        this.etapeRepository = etapeRepository;
        this.stageRepository = stageRepository;
        this.mesStagesService = mesStagesService;
    }

    // ===== LISTER =====

    @Transactional(readOnly = true)
    public List<EtapeStage> listerEtapes(Long stageId) {

        chercherStage(stageId);

        return etapeRepository
                .findByStage_IdOrderByOrdreAsc(stageId);
    }

    // ===== CHERCHER =====

    @Transactional(readOnly = true)
    public EtapeStage chercherEtape(Long stageId, Long id) {

        EtapeStage etape = etapeRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Étape introuvable"
                    )
                );

        if (!etape.getStage().getId().equals(stageId)) {
            throw new ResourceNotFoundException(
                "Cette étape n'appartient pas à ce stage"
            );
        }

        return etape;
    }

    // ===== AJOUTER =====

    @Transactional
    public EtapeStage ajouterEtape(
            Long stageId,
            EtapeStageDonnees donnees) {

        valider(donnees);

        Stage stage = verrouillerStage(stageId);

        verifierOrdre(stageId, donnees.ordre(), null);

        EtapeStage etape = new EtapeStage();

        remplir(etape, donnees);
        etape.setStatut(StatutEtape.A_FAIRE);
        etape.setStage(stage);

        return etapeRepository.save(etape);
    }

    // ===== MODIFIER =====

    @Transactional
    public EtapeStage modifierDefinitionEtape(Long stageId, Long id, EtapeStageDonnees donnees) {
        verrouillerStage(stageId);
        EtapeStage etape = chercherEtape(stageId, id);
        valider(donnees);
        verifierOrdre(stageId, donnees.ordre(), etape.getId());

        remplir(etape, donnees);

        return etapeRepository.save(etape);
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerEtape(Long stageId, Long id) {

        verrouillerStage(stageId);
        EtapeStage etape = chercherEtape(stageId, id);

        etapeRepository.delete(etape);
    }

    // Appelée par l'espace étudiant après vérification et verrouillage du stage.
    EtapeStage declarerAvancement(Long stageId, Long etapeId, String commentaire) {
        EtapeStage etape = chercherEtapePourSuivi(stageId, etapeId);
        if (!etape.isDeclarationAutorisee()) {
            throw new BusinessConflictException("Cette étape est déjà validée.");
        }
        if (commentaire == null || commentaire.isBlank() || commentaire.length() > 2000) {
            throw new IllegalArgumentException("Saisissez un commentaire d'avancement de 1 à 2000 caractères.");
        }
        etape.setCommentaireAvancement(commentaire.strip());
        etape.setStatut(StatutEtape.EN_COURS);
        return etape;
    }

    @Transactional
    public EtapeStage validerEtape(String username, Long stageId, Long etapeId) {
        mesStagesService.verrouillerStageEnseignant(username, stageId);
        EtapeStage etape = chercherEtapePourSuivi(stageId, etapeId);
        if (!etape.isValidationAttendue()) {
            throw new BusinessConflictException("Seule une étape déclarée et en cours peut être validée.");
        }
        etape.setStatut(StatutEtape.VALIDEE);
        etape.setDateValidation(LocalDate.now());
        return etape;
    }

    private EtapeStage chercherEtapePourSuivi(Long stageId, Long etapeId) {
        return etapeRepository.findByIdAndStage_Id(etapeId, stageId)
                .orElseThrow(() -> new AccessDeniedException("Cette étape est inaccessible pour ce stage"));
    }

    // ===== REMPLIR LES CHAMPS =====

    private void remplir(
            EtapeStage etape,
            EtapeStageDonnees donnees) {

        etape.setTitre(donnees.titre().trim());
        etape.setDescription(donnees.description());
        etape.setOrdre(donnees.ordre());
    }

    // ===== VALIDATION METIER =====

    private void valider(EtapeStageDonnees donnees) {

        // Vérifier titre et ordre
        if (donnees == null
                || donnees.titre() == null
                || donnees.titre().isBlank()
                || donnees.ordre() == null
                || donnees.ordre() < 1) {

            throw new IllegalArgumentException(
                "Titre et ordre valide sont obligatoires"
            );
        }

        // Vérifier la longueur des textes
        if (donnees.titre().length() > 255
                || (donnees.description() != null
                    && donnees.description().length() > 2000)) {

            throw new IllegalArgumentException(
                "Texte trop long"
            );
        }
    }

    // ===== VERIFIER QUE L'ORDRE EST UNIQUE =====

    private void verifierOrdre(
            Long stageId,
            Integer ordre,
            Long idExclu) {

        boolean existe = etapeRepository
                .findByStage_IdOrderByOrdreAsc(stageId)
                .stream()
                .anyMatch(e ->
                    Objects.equals(e.getOrdre(), ordre)
                    && !Objects.equals(e.getId(), idExclu)
                );

        if (existe) {
            throw new IllegalArgumentException(
                "Une autre étape possède déjà cet ordre"
            );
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

    private Stage verrouillerStage(Long stageId) {
        return stageRepository.verrouillerStage(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage introuvable"));
    }
}
