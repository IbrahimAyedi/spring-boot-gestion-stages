
package tn.iit.gestionstages.service;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.BusinessConflictException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EtudiantServiceTest {

    private EtudiantRepository repository;
    private StageRepository stageRepository;
    private EtudiantService service;

    // Initialisation avant chaque test
    @BeforeEach
    void setUp() {

        repository = mock(EtudiantRepository.class);
        stageRepository = mock(StageRepository.class);

        service = new EtudiantService(
            repository,
            stageRepository,
            mock(UtilisateurRepository.class)
        );
    }

    // Préparer un étudiant valide
    private Etudiant createEtudiant() {

        Etudiant etudiant = new Etudiant();

        etudiant.setMatricule("IIT20260015");
        etudiant.setNom("Ben Ali");
        etudiant.setPrenom("Ahmed");
        etudiant.setEmail("ahmed@iit.tn");
        etudiant.setFiliere("Genie Logiciel");

        return etudiant;
    }

    // ==========================================
    // TESTS : AJOUTER UN ETUDIANT
    // ==========================================

    // Test 1 : Ajout réussi
    @Test
    void testAjouterEtudiantValide() {

        Etudiant etudiant = createEtudiant();

        when(repository.save(etudiant))
                .thenReturn(etudiant);

        Etudiant resultat = service.ajouterEtudiant(etudiant);

        assertNotNull(resultat);
        assertEquals("IIT20260015", resultat.getMatricule());

        verify(repository).save(etudiant);
    }

    // Test 2 : Matricule déjà utilisé
    @Test
    void testMatriculeExistant() {

        Etudiant etudiant = createEtudiant();

        when(repository.existsByMatricule("IIT20260015"))
                .thenReturn(true);

        DuplicateResourceException erreur = assertThrows(
                DuplicateResourceException.class,
                () -> service.ajouterEtudiant(etudiant)
        );

        assertEquals(
                "Ce matricule existe déjà",
                erreur.getMessage()
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 3 : Email déjà utilisé
    @Test
    void testEmailExistant() {

        Etudiant etudiant = createEtudiant();

        when(repository.existsByEmail("ahmed@iit.tn"))
                .thenReturn(true);

        DuplicateResourceException erreur = assertThrows(
                DuplicateResourceException.class,
                () -> service.ajouterEtudiant(etudiant)
        );

        assertEquals(
                "Cet email existe déjà",
                erreur.getMessage()
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 4 : Champ obligatoire manquant
    @Test
    void testInformationsManquantes() {

        Etudiant etudiant = createEtudiant();
        etudiant.setNom("");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterEtudiant(etudiant)
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 5 : Nouvel étudiant avec ID
    @Test
    void testNouvelEtudiantAvecId() {

        Etudiant etudiant = createEtudiant();
        etudiant.setId(10L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterEtudiant(etudiant)
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 6 : Objet étudiant null
    @Test
    void testEtudiantNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterEtudiant(null)
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // ==========================================
    // TESTS : MODIFIER UN ETUDIANT
    // ==========================================

    // Test 7 : Modification réussie
    @Test
    void testModifierEtudiantValide() {

        Etudiant existant = createEtudiant();
        existant.setId(5L);
        existant.setEmail("ancien@iit.tn");
        existant.setFiliere("Informatique");

        Etudiant modifications = createEtudiant();
        modifications.setEmail("nouveau@iit.tn");
        modifications.setFiliere("Genie Logiciel");

        when(repository.findById(5L))
                .thenReturn(Optional.of(existant));

        when(repository.save(existant))
                .thenReturn(existant);

        Etudiant resultat =
                service.modifierEtudiant(5L, modifications);

        assertNotNull(resultat);
        assertEquals(Long.valueOf(5L), resultat.getId());
        assertEquals("nouveau@iit.tn", resultat.getEmail());
        assertEquals("Genie Logiciel", resultat.getFiliere());

        verify(repository).save(existant);
    }

    // Test 8 : Étudiant introuvable
    @Test
    void testModifierEtudiantIntrouvable() {

        Etudiant modifications = createEtudiant();

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException erreur = assertThrows(
                ResourceNotFoundException.class,
                () -> service.modifierEtudiant(99L, modifications)
        );

        assertEquals(
                "Étudiant introuvable avec l'ID : 99",
                erreur.getMessage()
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 9 : Matricule déjà utilisé
    @Test
    void testModifierMatriculeExistant() {

        Etudiant existant = createEtudiant();
        existant.setId(5L);

        Etudiant modifications = createEtudiant();

        when(repository.findById(5L))
                .thenReturn(Optional.of(existant));

        when(repository.existsByMatriculeAndIdNot(
                "IIT20260015", 5L))
                .thenReturn(true);

        DuplicateResourceException erreur = assertThrows(
                DuplicateResourceException.class,
                () -> service.modifierEtudiant(5L, modifications)
        );

        assertEquals(
                "Ce matricule est déjà utilisé par un autre étudiant",
                erreur.getMessage()
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 10 : Email déjà utilisé
    @Test
    void testModifierEmailExistant() {

        Etudiant existant = createEtudiant();
        existant.setId(5L);

        Etudiant modifications = createEtudiant();

        when(repository.findById(5L))
                .thenReturn(Optional.of(existant));

        when(repository.existsByEmailAndIdNot(
                "ahmed@iit.tn", 5L))
                .thenReturn(true);

        DuplicateResourceException erreur = assertThrows(
                DuplicateResourceException.class,
                () -> service.modifierEtudiant(5L, modifications)
        );

        assertEquals(
                "Cet email est déjà utilisé par un autre étudiant",
                erreur.getMessage()
        );

        verify(repository, never())
                .save(any(Etudiant.class));
    }

    // Test 11 : Tentative de changement d'ID
    @Test
    void testModifierEtudiantAvecIdDifferent() {

        Etudiant modifications = createEtudiant();
        modifications.setId(6L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.modifierEtudiant(5L, modifications)
        );

        verifyNoInteractions(repository);
        verifyNoInteractions(stageRepository);
    }

    // ==========================================
    // TESTS : SUPPRIMER UN ETUDIANT
    // ==========================================

    // Test 12 : Suppression réussie sans stage
    @Test
    void testSupprimerEtudiantSansStage() {

        Etudiant etudiant = createEtudiant();
        etudiant.setId(5L);

        when(repository.findById(5L))
                .thenReturn(Optional.of(etudiant));

        when(stageRepository.existsByEtudiant_Id(5L))
                .thenReturn(false);

        service.supprimerEtudiant(5L);

        verify(repository).findById(5L);
        verify(stageRepository).existsByEtudiant_Id(5L);
        verify(repository).delete(etudiant);
        verify(repository).flush();
    }

    // Test 13 : Suppression refusée si stages associés
    @Test
    void testSupprimerEtudiantAvecStages() {

        Etudiant etudiant = createEtudiant();
        etudiant.setId(5L);

        when(repository.findById(5L))
                .thenReturn(Optional.of(etudiant));

        when(stageRepository.existsByEtudiant_Id(5L))
                .thenReturn(true);

        BusinessConflictException erreur = assertThrows(
                BusinessConflictException.class,
                () -> service.supprimerEtudiant(5L)
        );

        assertEquals(
                "Impossible de supprimer un étudiant ayant des stages",
                erreur.getMessage()
        );

        verify(repository, never())
                .delete(any(Etudiant.class));
    }

    // Test 14 : Étudiant introuvable
    @Test
    void testSupprimerEtudiantIntrouvable() {

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException erreur = assertThrows(
                ResourceNotFoundException.class,
                () -> service.supprimerEtudiant(99L)
        );

        assertEquals(
                "Étudiant introuvable avec l'ID : 99",
                erreur.getMessage()
        );

        verifyNoInteractions(stageRepository);

        verify(repository, never())
                .delete(any(Etudiant.class));
    }

    @Test
    void testRefuseChampDepassant255Caracteres() {
        Etudiant etudiant = createEtudiant();
        etudiant.setNom("x".repeat(256));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterEtudiant(etudiant)
        );

        verify(repository, never()).save(any(Etudiant.class));
    }
}
