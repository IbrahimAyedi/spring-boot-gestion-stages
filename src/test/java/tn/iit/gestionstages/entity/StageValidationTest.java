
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

class StageValidationTest {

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

    private Stage createStage() {
        Stage stage = new Stage();

        stage.setSujet("Application Web");
        stage.setEtudiant(new Etudiant());
        stage.setEnseignant(new Enseignant());
        stage.setEntreprise(new Entreprise());

        return stage;
    }

    @Test
    void testDatesValides() {
        Stage stage = createStage();

        stage.setDateDebut(LocalDate.of(2027, 2, 1));
        stage.setDateFin(LocalDate.of(2027, 6, 30));

        Set<ConstraintViolation<Stage>> errors =
                validator.validate(stage);

        assertTrue(errors.isEmpty());
    }

    @Test
    void testDateFinAvantDateDebut() {
        Stage stage = createStage();

        stage.setDateDebut(LocalDate.of(2027, 6, 1));
        stage.setDateFin(LocalDate.of(2027, 2, 1));

        Set<ConstraintViolation<Stage>> errors =
                validator.validate(stage);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("dateRangeValid")
        ));
    }

    @Test
    void testDateFinManquante() {
        Stage stage = createStage();

        stage.setDateDebut(LocalDate.of(2027, 2, 1));
        stage.setDateFin(null);

        Set<ConstraintViolation<Stage>> errors =
                validator.validate(stage);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("dateFin")
        ));
    }
}
