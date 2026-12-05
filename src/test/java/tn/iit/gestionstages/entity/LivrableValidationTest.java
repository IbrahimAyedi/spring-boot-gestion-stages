
package tn.iit.gestionstages.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LivrableValidationTest {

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

    // Créer un livrable valide pour les tests
    private Livrable createLivrable() {
        Livrable livrable = new Livrable();

        livrable.setTitre("Rapport de stage");
        livrable.setDescription("Rapport d'analyse");
        livrable.setDateDepot(
            LocalDateTime.of(2027, 5, 20, 10, 30)
        );
        livrable.setStage(new Stage());

        return livrable;
    }

    // Test 1 : Description valide
    @Test
    void testLivrableAvecDescription() {
        Livrable livrable = createLivrable();

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.isEmpty());
    }

    // Test 2 : Lien HTTPS valide
    @Test
    void testLivrableAvecLien() {
        Livrable livrable = createLivrable();

        livrable.setDescription(null);
        livrable.setLien("https://github.com/exemple/projet");

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.isEmpty());
    }

    // Test 3 : Description et lien absents
    @Test
    void testContenuManquant() {
        Livrable livrable = createLivrable();

        livrable.setDescription(null);
        livrable.setLien(null);

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("contenuPresent")
        ));
    }

    // Test 4 : Format de lien invalide
    @Test
    void testLienInvalide() {
        Livrable livrable = createLivrable();

        livrable.setLien("ftp://exemple.com/rapport");

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("lien")
        ));
    }

    // Test 5 : Titre vide
    @Test
    void testTitreVide() {
        Livrable livrable = createLivrable();

        livrable.setTitre("   ");

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("titre")
        ));
    }

    // Test 6 : Date de dépôt manquante
    @Test
    void testDateDepotManquante() {
        Livrable livrable = createLivrable();

        livrable.setDateDepot(null);

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("dateDepot")
        ));
    }

    // Test 7 : Stage manquant
    @Test
    void testStageManquant() {
        Livrable livrable = createLivrable();

        livrable.setStage(null);

        Set<ConstraintViolation<Livrable>> errors =
                validator.validate(livrable);

        assertTrue(errors.stream().anyMatch(error ->
                error.getPropertyPath()
                     .toString()
                     .equals("stage")
        ));
    }
}
