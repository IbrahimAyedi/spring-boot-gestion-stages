
package tn.iit.gestionstages.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.iit.gestionstages.entity.Utilisateur;

public interface UtilisateurRepository
        extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEnseignant_Id(Long enseignantId);

    boolean existsByEtudiant_Id(Long etudiantId);

}
