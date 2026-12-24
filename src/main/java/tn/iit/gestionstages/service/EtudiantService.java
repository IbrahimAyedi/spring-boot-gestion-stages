
package tn.iit.gestionstages.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.DuplicateResourceException;

import tn.iit.gestionstages.exception.BusinessConflictException;

@Service
public class EtudiantService {

    private final EtudiantRepository etudiantRepository;
    private final StageRepository stageRepository;
    private final UtilisateurRepository utilisateurRepository;

    // Dependency Injection
    public EtudiantService(
            EtudiantRepository etudiantRepository,
            StageRepository stageRepository,
            UtilisateurRepository utilisateurRepository) {

        this.etudiantRepository = etudiantRepository;
        this.stageRepository = stageRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    // 1. Lister tous les etudiants
    @Transactional(readOnly = true)
    public List<Etudiant> listerEtudiants() {
        return etudiantRepository.findAll();
    }

    // 2. Chercher un etudiant par ID
    @Transactional(readOnly = true)
    public Optional<Etudiant> chercherEtudiant(Long id) {
        return etudiantRepository.findById(id);
    }

    // 3. Ajouter un etudiant
    @Transactional
    public Etudiant ajouterEtudiant(Etudiant etudiant) {

        if (etudiant == null) {
            throw new IllegalArgumentException(
                "Les données de l'étudiant sont obligatoires"
            );
        }

        if (etudiant.getId() != null) {
            throw new IllegalArgumentException(
                "Un nouvel étudiant ne doit pas avoir d'ID"
            );
        }

        if (etudiant.getMatricule() == null
                || etudiant.getMatricule().isBlank()
                || etudiant.getNom() == null
                || etudiant.getNom().isBlank()
                || etudiant.getPrenom() == null
                || etudiant.getPrenom().isBlank()
                || etudiant.getEmail() == null
                || etudiant.getEmail().isBlank()) {

            throw new IllegalArgumentException(
                "Les champs obligatoires doivent être renseignés"
            );
        }

        // Matricule deja utilise
        if (etudiantRepository.existsByMatricule(
                etudiant.getMatricule())) {

            throw new DuplicateResourceException(
                "Ce matricule existe déjà"
            );
        }

        // Email deja utilise
        if (etudiantRepository.existsByEmail(
                etudiant.getEmail())) {

            throw new DuplicateResourceException(
                "Cet email existe déjà"
            );
        }

        return etudiantRepository.save(etudiant);
    }

    // 4. Modifier un etudiant
    @Transactional
    public Etudiant modifierEtudiant(
            Long id, Etudiant modifications) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                "L'ID de l'étudiant est invalide"
            );
        }

        if (modifications == null) {
            throw new IllegalArgumentException(
                "Les modifications sont obligatoires"
            );
        }

        if (modifications.getId() != null
                && !id.equals(modifications.getId())) {

            throw new IllegalArgumentException(
                "L'ID de l'étudiant ne peut pas être modifié"
            );
        }

        // Chercher l'etudiant existant
        Etudiant etudiantExistant = etudiantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Étudiant introuvable avec l'ID : " + id
            ));

        // Verification des champs obligatoires
        if (modifications.getMatricule() == null
                || modifications.getMatricule().isBlank()
                || modifications.getNom() == null
                || modifications.getNom().isBlank()
                || modifications.getPrenom() == null
                || modifications.getPrenom().isBlank()
                || modifications.getEmail() == null
                || modifications.getEmail().isBlank()) {

            throw new IllegalArgumentException(
                "Les champs obligatoires doivent être renseignés"
            );
        }

        // Verifier l'unicite du matricule
        if (etudiantRepository.existsByMatriculeAndIdNot(
                modifications.getMatricule(), id)) {

            throw new DuplicateResourceException(
                "Ce matricule est déjà utilisé par un autre étudiant"
            );
        }

        // Verifier l'unicite de l'email
        if (etudiantRepository.existsByEmailAndIdNot(
                modifications.getEmail(), id)) {

            throw new DuplicateResourceException(
                "Cet email est déjà utilisé par un autre étudiant"
            );
        }

        // Appliquer les modifications
        etudiantExistant.setMatricule(modifications.getMatricule());
        etudiantExistant.setNom(modifications.getNom());
        etudiantExistant.setPrenom(modifications.getPrenom());
        etudiantExistant.setEmail(modifications.getEmail());
        etudiantExistant.setFiliere(modifications.getFiliere());

        return etudiantRepository.save(etudiantExistant);
    }

    // 5. Supprimer un etudiant
    @Transactional
    public void supprimerEtudiant(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                "L'ID de l'étudiant est invalide"
            );
        }

        Etudiant etudiant = etudiantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Étudiant introuvable avec l'ID : " + id
            ));

        if (stageRepository.existsByEtudiant_Id(id)) {
            throw new BusinessConflictException("Impossible de supprimer un étudiant ayant des stages");
        }

        if (utilisateurRepository.existsByEtudiant_Id(id)) {
            throw new BusinessConflictException(
                    "Impossible de supprimer un étudiant associé à un compte utilisateur");
        }

        try {
            etudiantRepository.delete(etudiant);
            etudiantRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException cause
                    && "23503".equals(cause.getSQLState())) {
                throw new BusinessConflictException("Impossible de supprimer un étudiant encore référencé");
            }
            throw ex;
        } catch (OptimisticLockingFailureException ex) {
            throw new ResourceNotFoundException("Étudiant introuvable avec l'ID : " + id);
        }
    }
}
