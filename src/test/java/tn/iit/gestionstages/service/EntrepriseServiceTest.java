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

import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.repository.EntrepriseRepository;
import tn.iit.gestionstages.repository.StageRepository;

class EntrepriseServiceTest {

    private EntrepriseRepository entrepriseRepository;
    private StageRepository stageRepository;
    private EntrepriseService service;

    @BeforeEach
    void setUp() {
        entrepriseRepository = mock(EntrepriseRepository.class);
        stageRepository = mock(StageRepository.class);
        service = new EntrepriseService(entrepriseRepository, stageRepository);
    }

    private Entreprise creerEntreprise() {
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Tech Sfax");
        entreprise.setAdresse("Route de Tunis");
        entreprise.setEmail("contact@techsfax.example.test");
        entreprise.setTelephone("74000000");
        return entreprise;
    }

    @Test
    void ajouteEntrepriseValide() {
        Entreprise entreprise = creerEntreprise();
        when(entrepriseRepository.save(entreprise)).thenReturn(entreprise);

        Entreprise resultat = service.ajouterEntreprise(entreprise);

        assertNotNull(resultat);
        assertEquals("Tech Sfax", resultat.getNom());
        verify(entrepriseRepository).save(entreprise);
    }

    @Test
    void refuseAjoutSansNom() {
        Entreprise entreprise = creerEntreprise();
        entreprise.setNom(" ");

        assertThrows(IllegalArgumentException.class, () -> service.ajouterEntreprise(entreprise));
        verify(entrepriseRepository, never()).save(any());
    }

    @Test
    void modifieEntrepriseExistante() {
        Entreprise existante = creerEntreprise();
        existante.setId(21L);

        Entreprise modifications = creerEntreprise();
        modifications.setAdresse("Sfax Jadida");

        when(entrepriseRepository.findById(21L)).thenReturn(Optional.of(existante));
        when(entrepriseRepository.saveAndFlush(existante)).thenReturn(existante);

        Entreprise resultat = service.modifierEntreprise(21L, modifications);

        assertEquals("Sfax Jadida", resultat.getAdresse());
        verify(entrepriseRepository).saveAndFlush(existante);
    }

    @Test
    void refuseModificationSiEntrepriseSupprimeeEntreTemps() {
        Entreprise existante = creerEntreprise();
        when(entrepriseRepository.findById(21L)).thenReturn(Optional.of(existante));
        when(entrepriseRepository.saveAndFlush(existante)).thenThrow(OptimisticLockingFailureException.class);

        assertThrows(ResourceNotFoundException.class, () -> service.modifierEntreprise(21L, creerEntreprise()));
    }

    @Test
    void supprimeEntrepriseSansStage() {
        Entreprise existante = creerEntreprise();
        existante.setId(21L);

        when(entrepriseRepository.findById(21L)).thenReturn(Optional.of(existante));
        when(stageRepository.findByEntreprise_Id(21L)).thenReturn(List.of());

        service.supprimerEntreprise(21L);

        verify(entrepriseRepository).delete(existante);
    }

    @Test
    void refuseSuppressionSiEntrepriseAssocieeAUnStage() {
        Entreprise existante = creerEntreprise();
        existante.setId(21L);

        when(entrepriseRepository.findById(21L)).thenReturn(Optional.of(existante));
        when(stageRepository.findByEntreprise_Id(21L)).thenReturn(List.of(new Stage()));

        BusinessConflictException erreur = assertThrows(
                BusinessConflictException.class,
                () -> service.supprimerEntreprise(21L));

        assertEquals("Impossible de supprimer une entreprise associée à un stage", erreur.getMessage());
        verify(entrepriseRepository, never()).delete(any());
    }

    @Test
    void refuseSuppressionSiUnStageEstAssocieEntreTemps() {
        when(entrepriseRepository.findById(21L)).thenReturn(Optional.of(creerEntreprise()));
        doThrow(new DataIntegrityViolationException("Clé étrangère", new SQLException("", "23503")))
                .when(entrepriseRepository).flush();

        assertThrows(BusinessConflictException.class, () -> service.supprimerEntreprise(21L));
    }

    @Test
    void retourneIntrouvableSiUnAutreAppelSupprimeLaMemeEntreprise() {
        when(entrepriseRepository.findById(21L)).thenReturn(Optional.of(creerEntreprise()));
        doThrow(OptimisticLockingFailureException.class).when(entrepriseRepository).flush();

        assertThrows(ResourceNotFoundException.class, () -> service.supprimerEntreprise(21L));
    }

    @Test
    void refuseSuppressionSiEntrepriseIntrouvable() {
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.supprimerEntreprise(99L));
        verify(entrepriseRepository, never()).delete(any());
    }
}
