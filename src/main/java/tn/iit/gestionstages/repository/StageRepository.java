
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Stage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StageRepository
        extends JpaRepository<Stage, Long> {

    // Stages d'un étudiant
    List<Stage> findByEtudiant_Id(Long etudiantId);

    List<Stage> findByEnseignant_IdOrderByIdAsc(Long enseignantId);

    // Stages encadrés par un enseignant
    List<Stage> findByEnseignant_Id(Long enseignantId);

    // Stages dans une entreprise
    List<Stage> findByEntreprise_Id(Long entrepriseId);

    // Stages d'un étudiant, du plus récent au plus ancien
    List<Stage> findByEtudiant_IdOrderByDateDebutDesc(
            Long etudiantId
    );


    // Vérifier si un étudiant possède au moins un stage
    boolean existsByEtudiant_Id(Long etudiantId);

    boolean existsByIdAndEnseignant_Id(Long stageId, Long enseignantId);

    Optional<Stage> findByIdAndEtudiant_Id(Long stageId, Long etudiantId);


}
