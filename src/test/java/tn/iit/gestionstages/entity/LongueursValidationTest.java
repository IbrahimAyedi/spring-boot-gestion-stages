package tn.iit.gestionstages.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import jakarta.validation.Validation;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import tn.iit.gestionstages.controller.mvc.form.EnseignantForm;
import tn.iit.gestionstages.controller.mvc.form.EntrepriseForm;
import tn.iit.gestionstages.controller.mvc.form.StageForm;
import tn.iit.gestionstages.dto.EnseignantRequest;
import tn.iit.gestionstages.dto.EntrepriseRequest;
import tn.iit.gestionstages.dto.StageRequest;

class LongueursValidationTest {
    @ParameterizedTest
    @CsvSource({"stage,sujet", "enseignant,nom", "enseignant,prenom", "enseignant,email",
            "enseignant,specialite", "entreprise,nom", "entreprise,adresse", "entreprise,email",
            "entreprise,telephone"})
    void memeLimiteSurLesTroisCouches(String ressource, String champ) {
        List<Class<?>> types = switch (ressource) {
            case "stage" -> List.of(StageForm.class, StageRequest.class, Stage.class);
            case "enseignant" -> List.of(EnseignantForm.class, EnseignantRequest.class, Enseignant.class);
            default -> List.of(EntrepriseForm.class, EntrepriseRequest.class, Entreprise.class);
        };
        String limite = champ.equals("email")
                ? "a".repeat(60) + "@" + ("b".repeat(63) + ".").repeat(3) + "fr"
                : "x".repeat(255);
        assertThat(limite).hasSize(255);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (Class<?> type : types) {
                assertThat(validator.validateValue(type, champ, limite)).as(type.getName()).isEmpty();
                assertThat(validator.validateValue(type, champ, "x" + limite)).as(type.getName())
                        .anyMatch(v -> v.getConstraintDescriptor().getAnnotation() instanceof Size);
            }
        }
    }
}
