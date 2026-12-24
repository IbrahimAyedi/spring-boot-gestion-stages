package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.controller.mvc.form.LivrableForm;

public record LivrableRequest(
    @NotBlank @Size(max = 255) String titre,
    @Size(max = 2000) String description,
    @Size(max = 1000) String lien
) {
    public LivrableForm versFormulaire() {
        var form = new LivrableForm();
        form.setTitre(titre);
        form.setDescription(description);
        form.setLien(lien);
        return form;
    }
}
