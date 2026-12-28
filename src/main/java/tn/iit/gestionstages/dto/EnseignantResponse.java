package tn.iit.gestionstages.dto;

public record EnseignantResponse(

    Long id,
    String nom,
    String prenom,
    String email,
    String specialite,
    Boolean compteActif
) {
}
