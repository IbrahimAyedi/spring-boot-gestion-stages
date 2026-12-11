
package tn.iit.gestionstages.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.BusinessConflictException;

@Service
public class EnseignantService {

    private final EnseignantRepository enseignantRepository;
    private final StageRepository stageRepository;

    public EnseignantService(
            EnseignantRepository enseignantRepository,
            StageRepository stageRepository) {

        this.enseignantRepository = enseignantRepository;
        this.stageRepository = stageRepository;
    }

    // LISTER
    public List<Enseignant> listerEnseignants() {
        return enseignantRepository.findAll();
    }

    // CHERCHER PAR ID
    public Optional<Enseignant> chercherEnseignant(Long id) {
        return enseignantRepository.findById(id);
    }

    // AJOUTER
    public Enseignant ajouterEnseignant(Enseignant enseignant) {

        validerChamps(enseignant);

        if (enseignantRepository.existsByEmail(
                enseignant.getEmail())) {

            throw new DuplicateResourceException(
                "Cet email est déjà utilisé"
            );
        }

        return enseignantRepository.save(enseignant);
    }

    // MODIFIER
    public Enseignant modifierEnseignant(
            Long id,
            Enseignant donnees) {

        Enseignant existant = enseignantRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Enseignant introuvable"
                    )
                );

        validerChamps(donnees);

        Optional<Enseignant> memeEmail =
                enseignantRepository.findByEmail(
                    donnees.getEmail()
                );

        if (memeEmail.isPresent()
                && !memeEmail.get().getId().equals(id)) {

            throw new DuplicateResourceException(
                "Cet email est déjà utilisé"
            );
        }

        existant.setNom(donnees.getNom());
        existant.setPrenom(donnees.getPrenom());
        existant.setEmail(donnees.getEmail());
        existant.setSpecialite(donnees.getSpecialite());

        return enseignantRepository.save(existant);
    }

    // SUPPRIMER
    public void supprimerEnseignant(Long id) {

        Enseignant existant = enseignantRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Enseignant introuvable"
                    )
                );

        if (!stageRepository.findByEnseignant_Id(id).isEmpty()) {
            throw new BusinessConflictException(
                "Impossible de supprimer un enseignant "
                + "affecté à un stage"
            );
        }

        enseignantRepository.delete(existant);
    }

    // VALIDATION METIER
    private void validerChamps(Enseignant enseignant) {

        if (enseignant == null
                || enseignant.getNom() == null
                || enseignant.getNom().isBlank()
                || enseignant.getPrenom() == null
                || enseignant.getPrenom().isBlank()
                || enseignant.getEmail() == null
                || enseignant.getEmail().isBlank()) {

            throw new IllegalArgumentException(
                "Nom, prénom et email sont obligatoires"
            );
        }
    }
}
