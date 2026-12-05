
package tn.iit.gestionstages.controller.mvc.form;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

public class ObservationForm {

    @NotBlank(message = "L'observation est obligatoire")
    @Size(
        max = 2000,
        message = "Maximum 2000 caractères"
    )
    private String contenu;

    @Size(
        max = 2000,
        message = "Maximum 2000 caractères"
    )
    private String recommandation;

    @NotNull(message = "La date est obligatoire")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dateObservation;

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public String getRecommandation() {
        return recommandation;
    }

    public void setRecommandation(String recommandation) {
        this.recommandation = recommandation;
    }

    public LocalDateTime getDateObservation() {
        return dateObservation;
    }

    public void setDateObservation(LocalDateTime dateObservation) {
        this.dateObservation = dateObservation;
    }
}
