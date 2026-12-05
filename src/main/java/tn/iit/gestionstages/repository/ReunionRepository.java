
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Reunion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReunionRepository
        extends JpaRepository<Reunion, Long> {

    // Réunions d'un stage, de la plus récente à la plus ancienne
    List<Reunion> findByStage_IdOrderByDateReunionDesc(
            Long stageId
    );
}
