package tn.iit.gestionstages.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StageRequest(
    @NotBlank(message = "Le sujet du stage est obligatoire")
    @Size(max = 255)
    String sujet,

    @NotNull(message = "La date de début est obligatoire")
    LocalDate dateDebut,

    @NotNull(message = "La date de fin est obligatoire")
    LocalDate dateFin,

    @NotNull(message = "L'étudiant est obligatoire")
    Long etudiantId,

    @NotNull(message = "L'enseignant est obligatoire")
    Long enseignantId,

    @NotNull(message = "L'entreprise est obligatoire")
    Long entrepriseId
) {
}
