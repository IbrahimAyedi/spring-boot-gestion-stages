package tn.iit.gestionstages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AvancementRequest(@NotBlank @Size(max = 2000) String commentaire) {
}
