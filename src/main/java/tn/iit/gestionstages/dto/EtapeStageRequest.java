package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.service.EtapeStageService;

public record EtapeStageRequest(
    @NotBlank @Size(max = 255) String titre,
    @Size(max = 2000) String description,
    @NotNull @Positive Integer ordre
) {
    public EtapeStageService.EtapeStageDonnees versDonnees() {
        return new EtapeStageService.EtapeStageDonnees(titre, description, ordre);
    }
}
