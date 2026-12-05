
package tn.iit.gestionstages.controller.mvc.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;

public class LivrableForm {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(
        max = 255,
        message = "Maximum 255 caractères"
    )
    private String titre;

    @Size(
        max = 2000,
        message = "Maximum 2000 caractères"
    )
    private String description;

    @Size(
        max = 1000,
        message = "Maximum 1000 caractères"
    )
    private String lien;

    @AssertTrue(message = "Une description ou un lien est obligatoire")
    public boolean isContenuPresent() {
        return (description != null && !description.isBlank())
                || (lien != null && !lien.isBlank());
    }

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

    public String getLien() {
        return lien;
    }

    public void setLien(String lien) {
        this.lien = lien;
    }
}
