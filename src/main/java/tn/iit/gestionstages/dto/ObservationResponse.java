package tn.iit.gestionstages.dto;

import java.time.LocalDateTime;

import tn.iit.gestionstages.entity.Observation;

public record ObservationResponse(Long id, String contenu, String recommandation, LocalDateTime dateObservation) {

    public static ObservationResponse depuis(Observation observation) {
        return new ObservationResponse(observation.getId(), observation.getContenu(),
                observation.getRecommandation(), observation.getDateObservation());
    }
}
