
package tn.iit.gestionstages.controller.mvc.form;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EtapeStageForm {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255, message = "Maximum 255 caractères")
    private String titre;

    @Size(max = 2000, message = "Maximum 2000 caractères")
    private String description;

    @NotNull(message = "L'ordre est obligatoire")
    @Min(value = 1, message = "L'ordre doit être supérieur à 0")
    private Integer ordre;

    @NotBlank(message = "Le statut est obligatoire")
    @Pattern(
        regexp = "A_FAIRE|EN_COURS|VALIDEE",
        message = "Statut invalide"
    )
    private String statut = "A_FAIRE";

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public void setOrdre(Integer ordre) {
        this.ordre = ordre;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
