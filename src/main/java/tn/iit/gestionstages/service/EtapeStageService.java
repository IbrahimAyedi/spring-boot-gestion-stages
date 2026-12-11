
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
import tn.iit.gestionstages.controller.mvc.form.EtapeStageForm;

@Service
public class EtapeStageService {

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
            EtapeStageForm form) {

        valider(form);

        Stage stage = verrouillerStage(stageId);

        verifierOrdre(stageId, form.getOrdre(), null);

        EtapeStage etape = new EtapeStage();

        remplir(etape, form);
        etape.setStage(stage);

        return etapeRepository.save(etape);
    }

    // ===== MODIFIER =====

    @Transactional
    public EtapeStage modifierEtape(
            Long stageId,
            Long id,
            EtapeStageForm form) {

        verrouillerStage(stageId);
        EtapeStage etape = chercherEtape(stageId, id);

        return modifierEtape(stageId, etape, form);
    }

    @Transactional
    public EtapeStage modifierDefinitionEtape(Long stageId, Long id, EtapeStageForm form) {
        verrouillerStage(stageId);
        EtapeStage etape = chercherEtape(stageId, id);
        form.setStatut(etape.getStatut().name());
        return modifierEtape(stageId, etape, form);
    }

    private EtapeStage modifierEtape(Long stageId, EtapeStage etape, EtapeStageForm form) {
        valider(form);
        if (etape.getCommentaireAvancement() != null
                && etape.getStatut() != StatutEtape.valueOf(form.getStatut())) {
            throw new IllegalArgumentException("Le statut d'une étape déclarée relève du suivi pédagogique");
        }

        verifierOrdre(stageId, form.getOrdre(), etape.getId());

        remplir(etape, form);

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
            EtapeStageForm form) {

        etape.setTitre(form.getTitre().trim());
        etape.setDescription(form.getDescription());
        etape.setOrdre(form.getOrdre());

        etape.setStatut(StatutEtape.valueOf(form.getStatut()));

        // Enregistrer automatiquement la date de validation
        if ("VALIDEE".equals(form.getStatut())) {

            if (etape.getDateValidation() == null) {
                etape.setDateValidation(LocalDate.now());
            }

        } else {
            etape.setDateValidation(null);
        }
    }

    // ===== VALIDATION METIER =====

    private void valider(EtapeStageForm form) {

        // Vérifier titre et ordre
        if (form == null
                || form.getTitre() == null
                || form.getTitre().isBlank()
                || form.getOrdre() == null
                || form.getOrdre() < 1) {

            throw new IllegalArgumentException(
                "Titre et ordre valide sont obligatoires"
            );
        }

        // Vérifier le statut, y compris null
        if (form.getStatut() == null
                || !List.of(
                    "A_FAIRE", "EN_COURS", "VALIDEE"
                ).contains(form.getStatut())) {

            throw new IllegalArgumentException(
                "Statut invalide"
            );
        }

        // Vérifier la longueur des textes
        if (form.getTitre().length() > 255
                || (form.getDescription() != null
                    && form.getDescription().length() > 2000)) {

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
