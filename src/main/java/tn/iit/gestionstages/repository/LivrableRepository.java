
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Livrable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LivrableRepository
        extends JpaRepository<Livrable, Long> {

    // Livrables d'un stage, du plus récent au plus ancien
    List<Livrable> findByStage_IdOrderByDateDepotDesc(
            Long stageId
    );
}
