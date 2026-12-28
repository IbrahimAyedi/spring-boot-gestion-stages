package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.service.LivrableService;

public record LivrableRequest(
    @NotBlank @Size(max = 255) String titre,
    @Size(max = 2000) String description,
    @Size(max = 1000) String lien
) {
    public LivrableService.LivrableDonnees versDonnees() {
        return new LivrableService.LivrableDonnees(titre, description, lien);
    }
}
