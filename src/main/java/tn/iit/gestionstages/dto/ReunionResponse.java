package tn.iit.gestionstages.dto;

import java.time.LocalDateTime;

import tn.iit.gestionstages.entity.Reunion;

public record ReunionResponse(Long id, String sujet, LocalDateTime dateReunion, String compteRendu) {

    public static ReunionResponse depuis(Reunion reunion) {
        return new ReunionResponse(reunion.getId(), reunion.getSujet(), reunion.getDateReunion(),
                reunion.getCompteRendu());
    }
}
