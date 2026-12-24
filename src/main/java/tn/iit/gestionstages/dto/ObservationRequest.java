package tn.iit.gestionstages.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.entity.Observation;

public record ObservationRequest(
    @NotBlank @Size(max = 2000) String contenu,
    @Size(max = 2000) String recommandation,
    @NotNull LocalDateTime dateObservation
) {
    public Observation versObservation() {
        var observation = new Observation();
        observation.setContenu(contenu);
        observation.setRecommandation(recommandation);
        observation.setDateObservation(dateObservation);
        return observation;
    }
}
