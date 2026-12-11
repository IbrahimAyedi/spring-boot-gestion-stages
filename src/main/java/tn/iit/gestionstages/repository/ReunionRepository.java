
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Reunion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReunionRepository
        extends JpaRepository<Reunion, Long> {

    // Réunions d'un stage, de la plus récente à la plus ancienne
    List<Reunion> findByStage_IdOrderByDateReunionDesc(
            Long stageId
    );
    Optional<Reunion> findByIdAndStage_Id(Long reunionId, Long stageId);
}
