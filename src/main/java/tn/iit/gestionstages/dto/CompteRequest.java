package tn.iit.gestionstages.dto;

import java.util.Locale;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompteRequest(
        String action,
        String email,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String motDePasse,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String confirmationMotDePasse) {

    public record Identifiant(
            @NotBlank(message = "L’adresse email est obligatoire.")
            @Email(message = "Adresse email invalide.")
            @Size(max = 100, message = "L’adresse de connexion est limitée à 100 caractères.")
            String email) {}

    public static String normaliser(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @Override public String toString() { return "CompteRequest"; }
}
