package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EntrepriseRequest(

    @NotBlank(message = "Le nom de l'entreprise est obligatoire")
    @Size(max = 255)
    String nom,

    @Size(max = 255)
    String adresse,

    @Email(message = "L'adresse email est invalide")
    @Size(max = 255)
    String email,

    @Size(max = 255)
    String telephone

) {
}
