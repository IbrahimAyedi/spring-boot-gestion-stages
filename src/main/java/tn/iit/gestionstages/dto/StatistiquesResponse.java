package tn.iit.gestionstages.dto;

public record StatistiquesResponse(
    long etudiants,
    long enseignants,
    long entreprises,
    long stages,
    long reunions,
    long observations,
    long etapes,
    long livrables
) {
}
