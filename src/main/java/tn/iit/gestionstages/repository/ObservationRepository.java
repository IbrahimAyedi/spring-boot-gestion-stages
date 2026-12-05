
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Observation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObservationRepository
        extends JpaRepository<Observation, Long> {

    // Observations d'un stage, de la plus récente à la plus ancienne
    List<Observation> findByStage_IdOrderByDateObservationDesc(
            Long stageId
    );
}
