
package tn.iit.gestionstages.repository;

import tn.iit.gestionstages.entity.Entreprise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EntrepriseRepository
        extends JpaRepository<Entreprise, Long> {

    List<Entreprise> findByNomContainingIgnoreCase(String nom);

}
