package tn.iit.gestionstages.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import tn.iit.gestionstages.controller.mvc.form.LivrableForm;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@ExtendWith(MockitoExtension.class)
class EspaceEtudiantServiceTest {
    private static final String USERNAME = "student-test";
    private static final Long STUDENT_ID = 10L;
    private static final Long STAGE_ID = 42L;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private StageRepository stageRepository;

    @Mock
    private LivrableService livrableService;

    @InjectMocks
    private EspaceEtudiantService espaceEtudiantService;

    @Test
    void submitsOnlyAfterLoadingTheAuthenticatedStudentsOwnedStage() {
        Utilisateur utilisateur = activeStudent();
        LivrableForm form = new LivrableForm();
        form.setTitre("Rapport");
        form.setDescription("Final report");
        Livrable livrable = new Livrable();

        when(utilisateurRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(utilisateur));
        when(stageRepository.verrouillerStageEtudiant(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));
        when(livrableService.ajouterLivrable(STAGE_ID, form))
                .thenReturn(livrable);

        assertSame(
                livrable,
                espaceEtudiantService.soumettreLivrable(USERNAME, STAGE_ID, form));

        var order = inOrder(utilisateurRepository, stageRepository, livrableService);
        order.verify(utilisateurRepository).findByUsername(USERNAME);
        order.verify(stageRepository).verrouillerStageEtudiant(STAGE_ID, STUDENT_ID);
        order.verify(livrableService).ajouterLivrable(STAGE_ID, form);
    }

    @Test
    void rejectsSubmissionForAnotherStudentsStageBeforeCallingLivrableService() {
        when(utilisateurRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(activeStudent()));
        when(stageRepository.verrouillerStageEtudiant(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> espaceEtudiantService.soumettreLivrable(
                        USERNAME,
                        STAGE_ID,
                        new LivrableForm()));

        verifyNoInteractions(livrableService);
    }

    private Utilisateur activeStudent() {
        Etudiant etudiant = new Etudiant();
        etudiant.setId(STUDENT_ID);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(USERNAME);
        utilisateur.setRole(RoleUtilisateur.ETUDIANT);
        utilisateur.setActif(true);
        utilisateur.setEtudiant(etudiant);
        return utilisateur;
    }

    private Stage stage() {
        Stage stage = new Stage();
        stage.setId(STAGE_ID);
        return stage;
    }
}
