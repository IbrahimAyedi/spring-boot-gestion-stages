
package tn.iit.gestionstages.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@ExtendWith(MockitoExtension.class)
class MesStagesServiceTest {

    @Mock
    private StageRepository stageRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private MesStagesService mesStagesService;

    @Test
    void enseignantVoitUniquementSesStages() {

        Enseignant enseignant = new Enseignant();
        enseignant.setId(2L);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername("enseignant");
        utilisateur.setRole(RoleUtilisateur.ENSEIGNANT);
        utilisateur.setActif(true);
        utilisateur.setEnseignant(enseignant);

        Stage stageAutorise = new Stage();
        stageAutorise.setId(2L);

        when(utilisateurRepository.findByUsername("enseignant"))
                .thenReturn(Optional.of(utilisateur));

        when(stageRepository
                .findByEnseignant_IdOrderByIdAsc(2L))
                .thenReturn(List.of(stageAutorise));

        List<Stage> resultat =
                mesStagesService.getStagesEnseignant("enseignant");

        assertEquals(1, resultat.size());
        assertEquals(2L, resultat.get(0).getId());

        verify(stageRepository)
                .findByEnseignant_IdOrderByIdAsc(2L);
    }

    @Test
    void etudiantNePeutPasAccederAuxStagesEnseignant() {

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setRole(RoleUtilisateur.ETUDIANT);
        utilisateur.setActif(true);

        when(utilisateurRepository.findByUsername("etudiant"))
                .thenReturn(Optional.of(utilisateur));

        assertThrows(
                AccessDeniedException.class,
                () -> mesStagesService.getStagesEnseignant("etudiant")
        );

        verifyNoInteractions(stageRepository);
    }

    @Test
    void compteInactifEstRefuse() {

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setRole(RoleUtilisateur.ENSEIGNANT);
        utilisateur.setActif(false);

        when(utilisateurRepository.findByUsername("enseignant"))
                .thenReturn(Optional.of(utilisateur));

        assertThrows(
                AccessDeniedException.class,
                () -> mesStagesService.getStagesEnseignant("enseignant")
        );

        verifyNoInteractions(stageRepository);
    }

    @Test
    void enseignantSansLiaisonEstRefuse() {

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setRole(RoleUtilisateur.ENSEIGNANT);
        utilisateur.setActif(true);

        when(utilisateurRepository.findByUsername("enseignant"))
                .thenReturn(Optional.of(utilisateur));

        assertThrows(
                AccessDeniedException.class,
                () -> mesStagesService.getStagesEnseignant("enseignant")
        );

        verifyNoInteractions(stageRepository);
    }

    @Test
    void utilisateurInconnuEstRefuse() {

        when(utilisateurRepository.findByUsername("inconnu"))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> mesStagesService.getStagesEnseignant("inconnu")
        );

        verifyNoInteractions(stageRepository);
    }

@Test
void enseignantPeutAccederSonStage() {

    Enseignant enseignant = new Enseignant();
    enseignant.setId(2L);

    Utilisateur utilisateur = new Utilisateur();
    utilisateur.setUsername("enseignant");
    utilisateur.setRole(RoleUtilisateur.ENSEIGNANT);
    utilisateur.setActif(true);
    utilisateur.setEnseignant(enseignant);

    when(utilisateurRepository.findByUsername("enseignant"))
            .thenReturn(Optional.of(utilisateur));

    when(stageRepository.existsByIdAndEnseignant_Id(2L, 2L))
            .thenReturn(true);

    assertDoesNotThrow(() ->
            mesStagesService.verifierAccesStageEnseignant(
                    "enseignant", 2L
            )
    );

    verify(stageRepository)
            .existsByIdAndEnseignant_Id(2L, 2L);
}

@Test
void enseignantNePeutPasAccederStageAutreEnseignant() {

    Enseignant enseignant = new Enseignant();
    enseignant.setId(2L);

    Utilisateur utilisateur = new Utilisateur();
    utilisateur.setUsername("enseignant");
    utilisateur.setRole(RoleUtilisateur.ENSEIGNANT);
    utilisateur.setActif(true);
    utilisateur.setEnseignant(enseignant);

    when(utilisateurRepository.findByUsername("enseignant"))
            .thenReturn(Optional.of(utilisateur));

    when(stageRepository.existsByIdAndEnseignant_Id(1L, 2L))
            .thenReturn(false);

    assertThrows(
            AccessDeniedException.class,
            () -> mesStagesService.verifierAccesStageEnseignant(
                    "enseignant", 1L
            )
    );

    verify(stageRepository)
            .existsByIdAndEnseignant_Id(1L, 2L);
}

}
