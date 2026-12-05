
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EtudiantRepository
        extends JpaRepository<Etudiant, Long> {

    Optional<Etudiant> findByMatricule(String matricule);

    boolean existsByMatricule(String matricule);

    boolean existsByEmail(String email);

boolean existsByMatriculeAndIdNot(String matricule, Long id);

boolean existsByEmailAndIdNot(String email, Long id);
}
