
package tn.iit.gestionstages.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.BusinessConflictException;

@Service
public class EnseignantService {

    private final EnseignantRepository enseignantRepository;
    private final StageRepository stageRepository;
    private final UtilisateurRepository utilisateurRepository;

    public EnseignantService(
            EnseignantRepository enseignantRepository,
            StageRepository stageRepository,
            UtilisateurRepository utilisateurRepository) {

        this.enseignantRepository = enseignantRepository;
        this.stageRepository = stageRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    // LISTER
    @Transactional(readOnly = true)
    public List<Enseignant> listerEnseignants() {
        return enseignantRepository.findAll();
    }

    // CHERCHER PAR ID
    @Transactional(readOnly = true)
    public Optional<Enseignant> chercherEnseignant(Long id) {
        return enseignantRepository.findById(id);
    }

    // AJOUTER
    @Transactional
    Enseignant ajouterEnseignant(Enseignant enseignant) {

        validerChamps(enseignant);

        if (enseignantRepository.existsByEmail(
                enseignant.getEmail())) {

            throw new DuplicateResourceException(
                "Cet email est déjà utilisé"
            );
        }

        return enregistrerEnseignant(enseignant);
    }

    // MODIFIER
    @Transactional
    Enseignant modifierEnseignant(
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

        try {
            return enregistrerEnseignant(existant);
        } catch (OptimisticLockingFailureException ex) {
            throw new ResourceNotFoundException("Enseignant introuvable");
        }
    }

    // SUPPRIMER
    @Transactional
    void supprimerEnseignant(Long id) {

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

        // Préserver le compte utilisateur éventuellement rattaché à l'enseignant
        if (utilisateurRepository.existsByEnseignant_Id(id)) {
            throw new BusinessConflictException(
                "Impossible de supprimer un enseignant "
                + "associé à un compte utilisateur"
            );
        }

        try {
            enseignantRepository.delete(existant);
            enseignantRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException cause
                    && "23503".equals(cause.getSQLState())) {
                throw new BusinessConflictException(
                        "Impossible de supprimer un enseignant encore référencé");
            }
            throw ex;
        } catch (OptimisticLockingFailureException ex) {
            throw new ResourceNotFoundException("Enseignant introuvable");
        }
    }

    private Enseignant enregistrerEnseignant(Enseignant enseignant) {
        try {
            return enseignantRepository.saveAndFlush(enseignant);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException cause
                    && "23505".equals(cause.getSQLState())) {
                throw new DuplicateResourceException("Cet email est déjà utilisé");
            }
            throw ex;
        }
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
