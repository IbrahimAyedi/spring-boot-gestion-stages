
package tn.iit.gestionstages.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EtapeStageValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setup() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cleanup() {
        factory.close();
    }

    private EtapeStage createEtape() {
        EtapeStage etape = new EtapeStage();

        etape.setTitre("Conception UML");
        etape.setOrdre(1);
        etape.setStage(new Stage());

        return etape;
    }

    @Test
    void testEtapeAFaire() {
        EtapeStage etape = createEtape();

        etape.setStatut(EtapeStage.StatutEtape.A_FAIRE);

        assertTrue(validator.validate(etape).isEmpty());
    }

    @Test
    void testEtapeEnCours() {
        EtapeStage etape = createEtape();

        etape.setStatut(EtapeStage.StatutEtape.EN_COURS);

        assertTrue(validator.validate(etape).isEmpty());
    }

    @Test
    void testEtapeValideeAvecDate() {
        EtapeStage etape = createEtape();

        etape.setStatut(EtapeStage.StatutEtape.VALIDEE);
        etape.setDateValidation(LocalDate.of(2027, 5, 20));

        assertTrue(validator.validate(etape).isEmpty());
    }

    @Test
    void testEtapeValideeSansDate() {
        EtapeStage etape = createEtape();

        etape.setStatut(EtapeStage.StatutEtape.VALIDEE);

        Set<ConstraintViolation<EtapeStage>> errors =
                validator.validate(etape);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("validationCoherente")
        ));
    }

    @Test
    void testEtapeAFaireAvecDate() {
        EtapeStage etape = createEtape();

        etape.setStatut(EtapeStage.StatutEtape.A_FAIRE);
        etape.setDateValidation(LocalDate.of(2027, 5, 20));

        Set<ConstraintViolation<EtapeStage>> errors =
                validator.validate(etape);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("validationCoherente")
        ));
    }
}
