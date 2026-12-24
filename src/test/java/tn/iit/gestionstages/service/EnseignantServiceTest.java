package tn.iit.gestionstages.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

class EnseignantServiceTest {

    private EnseignantRepository enseignantRepository;
    private StageRepository stageRepository;
    private UtilisateurRepository utilisateurRepository;
    private EnseignantService service;

    @BeforeEach
    void setUp() {
        enseignantRepository = mock(EnseignantRepository.class);
        stageRepository = mock(StageRepository.class);
        utilisateurRepository = mock(UtilisateurRepository.class);
        service = new EnseignantService(
                enseignantRepository,
                stageRepository,
                utilisateurRepository);
    }

    private Enseignant creerEnseignant() {
        Enseignant enseignant = new Enseignant();
        enseignant.setNom("Trabelsi");
        enseignant.setPrenom("Sami");
        enseignant.setEmail("sami.trabelsi@example.test");
        enseignant.setSpecialite("Génie Logiciel");
        return enseignant;
    }

    @Test
    void ajouteEnseignantValide() {
        Enseignant enseignant = creerEnseignant();
        when(enseignantRepository.existsByEmail("sami.trabelsi@example.test")).thenReturn(false);
        when(enseignantRepository.saveAndFlush(enseignant)).thenReturn(enseignant);

        Enseignant resultat = service.ajouterEnseignant(enseignant);

        assertNotNull(resultat);
        assertEquals("sami.trabelsi@example.test", resultat.getEmail());
        verify(enseignantRepository).saveAndFlush(enseignant);
    }

    @Test
    void refuseAjoutAvecEmailExistant() {
        Enseignant enseignant = creerEnseignant();
        when(enseignantRepository.existsByEmail("sami.trabelsi@example.test")).thenReturn(true);

        DuplicateResourceException erreur = assertThrows(
                DuplicateResourceException.class,
                () -> service.ajouterEnseignant(enseignant));

        assertEquals("Cet email est déjà utilisé", erreur.getMessage());
        verify(enseignantRepository, never()).saveAndFlush(any());
    }

    @Test
    void refuseAjoutAvecChampsObligatoiresManquants() {
        Enseignant enseignant = creerEnseignant();
        enseignant.setNom(" ");

        assertThrows(IllegalArgumentException.class, () -> service.ajouterEnseignant(enseignant));
        verify(enseignantRepository, never()).saveAndFlush(any());
    }

    @Test
    void modifieEnseignantAvecMemeEmail() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);

        Enseignant modifications = creerEnseignant();
        modifications.setSpecialite("Sécurité");

        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(enseignantRepository.findByEmail("sami.trabelsi@example.test")).thenReturn(Optional.of(existant));
        when(enseignantRepository.saveAndFlush(existant)).thenReturn(existant);

        Enseignant resultat = service.modifierEnseignant(5L, modifications);

        assertEquals("Sécurité", resultat.getSpecialite());
        verify(enseignantRepository).saveAndFlush(existant);
    }

    @Test
    void refuseModificationAvecEmailDUnAutreEnseignant() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);

        Enseignant autre = creerEnseignant();
        autre.setId(9L);
        autre.setEmail("autre@example.test");

        Enseignant modifications = creerEnseignant();
        modifications.setEmail("autre@example.test");

        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(enseignantRepository.findByEmail("autre@example.test")).thenReturn(Optional.of(autre));

        assertThrows(
                DuplicateResourceException.class,
                () -> service.modifierEnseignant(5L, modifications));

        verify(enseignantRepository, never()).saveAndFlush(any());
    }

    @Test
    void refuseAjoutSiLaContrainteUniqueDetecteUnDoublonConcurrent() {
        Enseignant enseignant = creerEnseignant();
        when(enseignantRepository.saveAndFlush(enseignant)).thenThrow(
                new DataIntegrityViolationException("Contrainte unique", new SQLException("", "23505")));

        DuplicateResourceException erreur = assertThrows(DuplicateResourceException.class,
                () -> service.ajouterEnseignant(enseignant));
        assertEquals("Cet email est déjà utilisé", erreur.getMessage());
    }

    @Test
    void refuseModificationSiLaContrainteUniqueDetecteUnDoublonConcurrent() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);
        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(enseignantRepository.saveAndFlush(existant)).thenThrow(
                new DataIntegrityViolationException("Contrainte unique", new SQLException("", "23505")));

        assertThrows(DuplicateResourceException.class, () -> service.modifierEnseignant(5L, creerEnseignant()));
    }

    @Test
    void refuseModificationSiEnseignantSupprimeEntreTemps() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);
        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(enseignantRepository.saveAndFlush(existant)).thenThrow(OptimisticLockingFailureException.class);

        assertThrows(ResourceNotFoundException.class, () -> service.modifierEnseignant(5L, creerEnseignant()));
    }

    @Test
    void supprimeEnseignantSansRelation() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);

        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(stageRepository.findByEnseignant_Id(5L)).thenReturn(List.of());
        when(utilisateurRepository.existsByEnseignant_Id(5L)).thenReturn(false);

        service.supprimerEnseignant(5L);

        verify(enseignantRepository).delete(existant);
    }

    @Test
    void refuseSuppressionSiEnseignantAffecteAUnStage() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);

        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(stageRepository.findByEnseignant_Id(5L)).thenReturn(List.of(new Stage()));

        BusinessConflictException erreur = assertThrows(
                BusinessConflictException.class,
                () -> service.supprimerEnseignant(5L));

        assertEquals("Impossible de supprimer un enseignant affecté à un stage", erreur.getMessage());
        verify(enseignantRepository, never()).delete(any());
    }

    @Test
    void refuseSuppressionSiEnseignantLieAUnCompteUtilisateur() {
        Enseignant existant = creerEnseignant();
        existant.setId(5L);

        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(existant));
        when(stageRepository.findByEnseignant_Id(5L)).thenReturn(List.of());
        when(utilisateurRepository.existsByEnseignant_Id(5L)).thenReturn(true);

        BusinessConflictException erreur = assertThrows(
                BusinessConflictException.class,
                () -> service.supprimerEnseignant(5L));

        assertEquals("Impossible de supprimer un enseignant associé à un compte utilisateur", erreur.getMessage());
        verify(enseignantRepository, never()).delete(any());
    }

    @Test
    void refuseSuppressionSiEnseignantIntrouvable() {
        when(enseignantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.supprimerEnseignant(99L));
        verify(enseignantRepository, never()).delete(any());
    }

    @Test
    void refuseSuppressionSiUneReferenceEstAjouteeEntreTemps() {
        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(creerEnseignant()));
        doThrow(new DataIntegrityViolationException("Clé étrangère", new SQLException("", "23503")))
                .when(enseignantRepository).flush();

        assertThrows(BusinessConflictException.class, () -> service.supprimerEnseignant(5L));
    }

    @Test
    void retourneIntrouvableSiUnAutreAppelSupprimeLeMemeEnseignant() {
        when(enseignantRepository.findById(5L)).thenReturn(Optional.of(creerEnseignant()));
        doThrow(OptimisticLockingFailureException.class).when(enseignantRepository).flush();

        assertThrows(ResourceNotFoundException.class, () -> service.supprimerEnseignant(5L));
    }
}
