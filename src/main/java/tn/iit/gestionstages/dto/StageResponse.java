package tn.iit.gestionstages.dto;

import java.time.LocalDate;

import tn.iit.gestionstages.entity.Stage;

public record StageResponse(
    Long id,
    String sujet,
    LocalDate dateDebut,
    LocalDate dateFin,
    EtudiantAffecte etudiant,
    EnseignantAffecte enseignant,
    EntrepriseAffectee entreprise
) {
    public static StageResponse depuis(Stage stage) {
        var etudiant = stage.getEtudiant();
        var enseignant = stage.getEnseignant();
        var entreprise = stage.getEntreprise();
        return new StageResponse(stage.getId(), stage.getSujet(), stage.getDateDebut(), stage.getDateFin(),
                new EtudiantAffecte(etudiant.getId(), etudiant.getMatricule(), etudiant.getNom(), etudiant.getPrenom()),
                new EnseignantAffecte(enseignant.getId(), enseignant.getNom(), enseignant.getPrenom()),
                new EntrepriseAffectee(entreprise.getId(), entreprise.getNom()));
    }

    public record EtudiantAffecte(Long id, String matricule, String nom, String prenom) {
    }

    public record EnseignantAffecte(Long id, String nom, String prenom) {
    }

    public record EntrepriseAffectee(Long id, String nom) {
    }
}
