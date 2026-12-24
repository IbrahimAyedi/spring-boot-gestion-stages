
package tn.iit.gestionstages.repository;

import jakarta.persistence.LockModeType;
import tn.iit.gestionstages.entity.Stage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StageRepository
        extends JpaRepository<Stage, Long> {

    @EntityGraph(attributePaths = {"etudiant", "enseignant", "entreprise"})
    List<Stage> findAllByOrderByDateDebutDesc();

    @EntityGraph(attributePaths = {"etudiant", "enseignant", "entreprise"})
    Optional<Stage> findAvecRelationsById(Long id);

    // Stages d'un étudiant
    List<Stage> findByEtudiant_Id(Long etudiantId);

    @EntityGraph(attributePaths = {"etudiant", "enseignant", "entreprise"})
    List<Stage> findByEnseignant_IdOrderByIdAsc(Long enseignantId);

    // Stages encadrés par un enseignant
    List<Stage> findByEnseignant_Id(Long enseignantId);

    // Stages dans une entreprise
    List<Stage> findByEntreprise_Id(Long entrepriseId);

    // Stages d'un étudiant, du plus récent au plus ancien
    @EntityGraph(attributePaths = {"etudiant", "enseignant", "entreprise"})
    List<Stage> findByEtudiant_IdOrderByDateDebutDesc(
            Long etudiantId
    );


    // Vérifier si un étudiant possède au moins un stage
    boolean existsByEtudiant_Id(Long etudiantId);

    boolean existsByIdAndEnseignant_Id(Long stageId, Long enseignantId);

    boolean existsByIdAndEtudiant_Id(Long stageId, Long etudiantId);

    @EntityGraph(attributePaths = {"etudiant", "enseignant", "entreprise"})
    Optional<Stage> findByIdAndEtudiant_Id(Long stageId, Long etudiantId);

    @EntityGraph(attributePaths = {"etudiant", "enseignant", "entreprise"})
    Optional<Stage> findByIdAndEnseignant_Id(Long stageId, Long enseignantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stage s where s.id = :id")
    Optional<Stage> verrouillerStage(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stage s where s.id = :stageId and s.enseignant.id = :enseignantId")
    Optional<Stage> verrouillerStageEnseignant(Long stageId, Long enseignantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stage s where s.id = :stageId and s.etudiant.id = :etudiantId")
    Optional<Stage> verrouillerStageEtudiant(Long stageId, Long etudiantId);
}
