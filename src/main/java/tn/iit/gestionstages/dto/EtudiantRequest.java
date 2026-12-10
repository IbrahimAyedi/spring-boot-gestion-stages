
package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EtudiantRequest(

    @NotBlank(message = "Le matricule est obligatoire")
    @Pattern(regexp = "[0-9]{6}", message = "Le matricule doit contenir exactement 6 chiffres")
    String matricule,

    @NotBlank(message = "Le nom est obligatoire")
    String nom,

    @NotBlank(message = "Le prénom est obligatoire")
    String prenom,

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Le format de l'email est invalide")
    String email,

    String filiere

) {
}
