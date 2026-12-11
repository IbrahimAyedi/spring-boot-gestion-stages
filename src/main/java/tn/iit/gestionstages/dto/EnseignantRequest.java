package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnseignantRequest(

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 255)
    String nom,

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 255)
    String prenom,

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Le format de l'email est invalide")
    @Size(max = 255)
    String email,

    @Size(max = 255)
    String specialite

) {
}
