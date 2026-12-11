package tn.iit.gestionstages.dto;

import java.time.LocalDateTime;

import tn.iit.gestionstages.entity.Livrable;

public record LivrableResponse(Long id, String titre, String description, String lien, LocalDateTime dateDepot) {

    public static LivrableResponse depuis(Livrable livrable) {
        return new LivrableResponse(livrable.getId(), livrable.getTitre(), livrable.getDescription(),
                livrable.getLien(), livrable.getDateDepot());
    }
}
