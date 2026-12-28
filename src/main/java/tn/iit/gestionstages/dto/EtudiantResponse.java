
package tn.iit.gestionstages.dto;

public record EtudiantResponse(

    Long id,
    String matricule,
    String nom,
    String prenom,
    String email,
    String filiere,
    Boolean compteActif
) {
}
