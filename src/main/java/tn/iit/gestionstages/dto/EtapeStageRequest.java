package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.controller.mvc.form.EtapeStageForm;

public record EtapeStageRequest(
    @NotBlank @Size(max = 255) String titre,
    @Size(max = 2000) String description,
    @NotNull @Positive Integer ordre
) {
    public EtapeStageForm versFormulaire() {
        var form = new EtapeStageForm();
        form.setTitre(titre);
        form.setDescription(description);
        form.setOrdre(ordre);
        return form;
    }
}
