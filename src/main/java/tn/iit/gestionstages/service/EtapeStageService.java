
package tn.iit.gestionstages.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.BeanWrapperImpl;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.Stage;

import tn.iit.gestionstages.repository.EtapeStageRepository;
import tn.iit.gestionstages.repository.StageRepository;

import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.controller.mvc.form.EtapeStageForm;

@Service
public class EtapeStageService {

    private final EtapeStageRepository etapeRepository;
    private final StageRepository stageRepository;

    public EtapeStageService(
            EtapeStageRepository etapeRepository,
            StageRepository stageRepository) {

        this.etapeRepository = etapeRepository;
        this.stageRepository = stageRepository;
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

        Stage stage = chercherStage(stageId);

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

        EtapeStage etape = chercherEtape(stageId, id);

        valider(form);

        verifierOrdre(stageId, form.getOrdre(), id);

        remplir(etape, form);

        return etapeRepository.save(etape);
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerEtape(Long stageId, Long id) {

        EtapeStage etape = chercherEtape(stageId, id);

        etapeRepository.delete(etape);
    }

    // ===== REMPLIR LES CHAMPS =====

    private void remplir(
            EtapeStage etape,
            EtapeStageForm form) {

        etape.setTitre(form.getTitre().trim());
        etape.setDescription(form.getDescription());
        etape.setOrdre(form.getOrdre());

        // Conversion String -> Enum de l'Entity existante
        BeanWrapperImpl wrapper = new BeanWrapperImpl(etape);

        wrapper.setConversionService(
            DefaultConversionService.getSharedInstance()
        );

        wrapper.setPropertyValue("statut", form.getStatut());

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
}
