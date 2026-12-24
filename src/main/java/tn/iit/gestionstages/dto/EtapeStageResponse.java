package tn.iit.gestionstages.dto;

import java.time.LocalDate;

import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.EtapeStage.StatutEtape;

public record EtapeStageResponse(Long id, String titre, String description, Integer ordre,
        StatutEtape statut, String commentaireAvancement, LocalDate dateValidation) {

    public static EtapeStageResponse depuis(EtapeStage etape) {
        return new EtapeStageResponse(etape.getId(), etape.getTitre(), etape.getDescription(),
                etape.getOrdre(), etape.getStatut(), etape.getCommentaireAvancement(), etape.getDateValidation());
    }
}
