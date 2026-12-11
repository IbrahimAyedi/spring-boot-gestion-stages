
package tn.iit.gestionstages.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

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

    public List<Entreprise> listerEntreprises() {
        return entrepriseRepository.findAll();
    }

    // ===== CHERCHER PAR ID =====

    public Optional<Entreprise> chercherEntreprise(Long id) {
        return entrepriseRepository.findById(id);
    }

    // ===== AJOUTER =====

    public Entreprise ajouterEntreprise(Entreprise entreprise) {

        validerChamps(entreprise);

        return entrepriseRepository.save(entreprise);
    }

    // ===== MODIFIER =====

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

        return entrepriseRepository.save(existante);
    }

    // ===== SUPPRIMER =====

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

        entrepriseRepository.delete(existante);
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
