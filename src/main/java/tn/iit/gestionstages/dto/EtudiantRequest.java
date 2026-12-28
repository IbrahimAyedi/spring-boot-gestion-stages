
package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EtudiantRequest(

    @NotBlank(message = "Le matricule est obligatoire")
    @Pattern(regexp = "[0-9]{6}", message = "Le matricule doit contenir exactement 6 chiffres")
    String matricule,

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 255, message = "Le nom ne peut pas dépasser 255 caractères")
    String nom,

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 255, message = "Le prénom ne peut pas dépasser 255 caractères")
    String prenom,

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Le format de l'email est invalide")
    @Size(max = 255, message = "L'email ne peut pas dépasser 255 caractères")
    String email,

    @Size(max = 255, message = "La filière ne peut pas dépasser 255 caractères")
    String filiere,
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    String motDePasse,
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    String confirmationMotDePasse
) {
    public EtudiantRequest {
        email = CompteRequest.normaliser(email);
    }

    @Override public String toString() { return "EtudiantRequest"; }
}
