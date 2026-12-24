
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.EtapeStage.StatutEtape;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EtapeStageRepository
        extends JpaRepository<EtapeStage, Long> {

    // Toutes les étapes d'un stage, classées par ordre
    List<EtapeStage> findByStage_IdOrderByOrdreAsc(
            Long stageId
    );

    Optional<EtapeStage> findByIdAndStage_Id(Long id, Long stageId);

    // Les étapes d'un stage selon leur statut
    List<EtapeStage> findByStage_IdAndStatut(
            Long stageId,
            StatutEtape statut
    );
}
