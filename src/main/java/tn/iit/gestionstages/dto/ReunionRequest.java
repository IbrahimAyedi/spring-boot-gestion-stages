package tn.iit.gestionstages.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.entity.Reunion;

public record ReunionRequest(
    @NotBlank @Size(max = 255) String sujet,
    @NotNull LocalDateTime dateReunion,
    @Size(max = 2000) String compteRendu
) {
    public Reunion versReunion() {
        var reunion = new Reunion();
        reunion.setSujet(sujet);
        reunion.setDateReunion(dateReunion);
        reunion.setCompteRendu(compteRendu);
        return reunion;
    }
}
