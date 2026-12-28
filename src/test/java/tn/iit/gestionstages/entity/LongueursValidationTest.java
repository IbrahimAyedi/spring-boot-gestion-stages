package tn.iit.gestionstages.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import jakarta.validation.Validation;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import tn.iit.gestionstages.controller.mvc.form.EnseignantForm;
import tn.iit.gestionstages.controller.mvc.form.EntrepriseForm;
import tn.iit.gestionstages.controller.mvc.form.EtudiantForm;
import tn.iit.gestionstages.controller.mvc.form.EtapeStageForm;
import tn.iit.gestionstages.controller.mvc.form.LivrableForm;
import tn.iit.gestionstages.controller.mvc.form.ObservationForm;
import tn.iit.gestionstages.controller.mvc.form.ReunionForm;
import tn.iit.gestionstages.controller.mvc.form.StageForm;
import tn.iit.gestionstages.dto.EnseignantRequest;
import tn.iit.gestionstages.dto.EntrepriseRequest;
import tn.iit.gestionstages.dto.EtudiantRequest;
import tn.iit.gestionstages.dto.EtapeStageRequest;
import tn.iit.gestionstages.dto.LivrableRequest;
import tn.iit.gestionstages.dto.ObservationRequest;
import tn.iit.gestionstages.dto.ReunionRequest;
import tn.iit.gestionstages.dto.StageRequest;

class LongueursValidationTest {
    @ParameterizedTest
    @CsvSource({"stage,sujet,255", "enseignant,nom,255", "enseignant,prenom,255", "enseignant,email,255",
            "enseignant,specialite,255", "entreprise,nom,255", "entreprise,adresse,255", "entreprise,email,255",
            "entreprise,telephone,255", "etudiant,matricule,255", "etudiant,nom,255", "etudiant,prenom,255",
            "etudiant,email,255", "etudiant,filiere,255", "reunion,sujet,255", "reunion,compteRendu,2000",
            "etapestage,titre,255", "etapestage,description,2000", "livrable,titre,255",
            "livrable,description,2000", "observation,contenu,2000", "observation,recommandation,2000"})
    void memeLimiteSurLesTroisCouches(String ressource, String champ, int longueur) {
        List<Class<?>> types = switch (ressource) {
            case "stage" -> List.of(StageForm.class, StageRequest.class, Stage.class);
            case "enseignant" -> List.of(EnseignantForm.class, EnseignantRequest.class, Enseignant.class);
            case "etudiant" -> List.of(EtudiantForm.class, EtudiantRequest.class, Etudiant.class);
            case "reunion" -> List.of(ReunionForm.class, ReunionRequest.class, Reunion.class);
            case "etapestage" -> List.of(EtapeStageForm.class, EtapeStageRequest.class, EtapeStage.class);
            case "livrable" -> List.of(LivrableForm.class, LivrableRequest.class, Livrable.class);
            case "observation" -> List.of(ObservationForm.class, ObservationRequest.class, Observation.class);
            default -> List.of(EntrepriseForm.class, EntrepriseRequest.class, Entreprise.class);
        };
        String limite = champ.equals("email")
                ? "a".repeat(60) + "@" + ("b".repeat(63) + ".").repeat(3) + "fr"
                : "x".repeat(longueur);
        assertThat(limite).hasSize(longueur);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (Class<?> type : types) {
                if (ressource.equals("etudiant") && champ.equals("matricule") && type != Etudiant.class) {
                    continue;
                }
                assertThat(validator.validateValue(type, champ, limite)).as(type.getName()).isEmpty();
                assertThat(validator.validateValue(type, champ, "x" + limite)).as(type.getName())
                        .anyMatch(v -> v.getConstraintDescriptor().getAnnotation() instanceof Size);
            }
        }
    }
}
