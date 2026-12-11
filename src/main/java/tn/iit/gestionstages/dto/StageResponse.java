package tn.iit.gestionstages.dto;

import java.time.LocalDate;

public record StageResponse(
    Long id,
    String sujet,
    LocalDate dateDebut,
    LocalDate dateFin,
    EtudiantAffecte etudiant,
    EnseignantAffecte enseignant,
    EntrepriseAffectee entreprise
) {
    public record EtudiantAffecte(Long id, String matricule, String nom, String prenom) {
    }

    public record EnseignantAffecte(Long id, String nom, String prenom) {
    }

    public record EntrepriseAffectee(Long id, String nom) {
    }
}
