
package tn.iit.gestionstages.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.repository.EntrepriseRepository;
import tn.iit.gestionstages.repository.StageRepository;

import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.BusinessConflictException;

@Service
public class EntrepriseService {

    private final EntrepriseRepository entrepriseRepository;
    private final StageRepository stageRepository;

    public EntrepriseService(
            EntrepriseRepository entrepriseRepository,
            StageRepository stageRepository) {

        this.entrepriseRepository = entrepriseRepository;
        this.stageRepository = stageRepository;
    }

    // ===== LISTER =====

    @Transactional(readOnly = true)
    public List<Entreprise> listerEntreprises() {
        return entrepriseRepository.findAll();
    }

    // ===== CHERCHER PAR ID =====

    @Transactional(readOnly = true)
    public Optional<Entreprise> chercherEntreprise(Long id) {
        return entrepriseRepository.findById(id);
    }

    // ===== AJOUTER =====

    @Transactional
    public Entreprise ajouterEntreprise(Entreprise entreprise) {

        validerChamps(entreprise);

        return entrepriseRepository.save(entreprise);
    }

    // ===== MODIFIER =====

    @Transactional
    public Entreprise modifierEntreprise(
            Long id,
            Entreprise donnees) {

        Entreprise existante = entrepriseRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Entreprise introuvable"
                    )
                );

        validerChamps(donnees);

        existante.setNom(donnees.getNom());
        existante.setAdresse(donnees.getAdresse());
        existante.setEmail(donnees.getEmail());
        existante.setTelephone(donnees.getTelephone());

        try {
            return entrepriseRepository.saveAndFlush(existante);
        } catch (OptimisticLockingFailureException ex) {
            throw new ResourceNotFoundException("Entreprise introuvable");
        }
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerEntreprise(Long id) {

        Entreprise existante = entrepriseRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Entreprise introuvable"
                    )
                );

        if (!stageRepository.findByEntreprise_Id(id).isEmpty()) {

            throw new BusinessConflictException(
                "Impossible de supprimer une entreprise "
                + "associée à un stage"
            );
        }

        try {
            entrepriseRepository.delete(existante);
            entrepriseRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException cause
                    && "23503".equals(cause.getSQLState())) {
                throw new BusinessConflictException(
                        "Impossible de supprimer une entreprise associée à un stage");
            }
            throw ex;
        } catch (OptimisticLockingFailureException ex) {
            throw new ResourceNotFoundException("Entreprise introuvable");
        }
    }

    // ===== VALIDATION METIER =====

    private void validerChamps(Entreprise entreprise) {

        if (entreprise == null
                || entreprise.getNom() == null
                || entreprise.getNom().isBlank()) {

            throw new IllegalArgumentException(
                "Le nom de l'entreprise est obligatoire"
            );
        }
    }
}
