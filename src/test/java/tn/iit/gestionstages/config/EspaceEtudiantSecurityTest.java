package tn.iit.gestionstages.config;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import tn.iit.gestionstages.controller.mvc.SuiviStageMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tn.iit.gestionstages.controller.mvc.EspaceEtudiantMvcController;
import tn.iit.gestionstages.controller.mvc.LivrableMvcController;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.EspaceEtudiantService;
import tn.iit.gestionstages.service.EtapeStageService;
import tn.iit.gestionstages.service.LivrableService;
import tn.iit.gestionstages.service.ObservationService;
import tn.iit.gestionstages.service.StageService;

@WebMvcTest({EspaceEtudiantMvcController.class, LivrableMvcController.class})
@Import({SecurityConfig.class, SuiviStageMvc.class, EspaceEtudiantService.class})
class EspaceEtudiantSecurityTest {
    private static final String STUDENT_USERNAME = "etudiant-test";
    private static final Long STUDENT_ID = 10L;
    private static final Long STAGE_ID = 42L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private StageRepository stageRepository;

    @MockitoBean
    private EtapeStageService etapeStageService;

    @MockitoBean
    private LivrableService livrableService;

    @MockitoBean
    private ObservationService observationService;

    @MockitoBean
    private StageService stageService;

    @Test
    void studentCanViewOnlyTheirStageAndItsProgressAndDeliverables() throws Exception {
        arrangeStudent();
        Stage stage = stage();
        when(stageRepository.findByEtudiant_IdOrderByDateDebutDesc(STUDENT_ID))
                .thenReturn(List.of(stage));
        when(stageRepository.findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage));
        when(etapeStageService.listerEtapes(STAGE_ID))
                .thenReturn(List.of(step()));
        when(livrableService.listerLivrables(STAGE_ID))
                .thenReturn(List.of(livrable()));
        Observation observation = new Observation();
        observation.setContenu("Vérifier les résultats");
        observation.setRecommandation("Ajouter des tests");
        observation.setDateObservation(LocalDateTime.of(2026, 3, 11, 9, 0));
        when(observationService.listerObservations(STAGE_ID)).thenReturn(List.of(observation));
        MockHttpSession session = authenticatedSession(RoleUtilisateur.ETUDIANT);

        mvc.perform(get("/mon-stage")
                        .session(session)
                        .param("etudiantId", "999"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Stage personnel")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Entreprise Exemple")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Anne Exemple")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "href=\"/mon-stage/42\"")));
        mvc.perform(get("/mon-stage/42").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Étape de test")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Entreprise Exemple")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Anne Exemple")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Rapport de test")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("11/03/2026 09:00")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vérifier les résultats")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ajouter des tests")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Consulter")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "href=\"/mon-stage/42/livrables/nouveau\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Modifier"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Supprimer"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("type=\"file\""))));

        verify(stageRepository).findByEtudiant_IdOrderByDateDebutDesc(STUDENT_ID);
        var order = inOrder(stageRepository, etapeStageService, livrableService, observationService);
        order.verify(stageRepository).findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID);
        order.verify(etapeStageService).listerEtapes(STAGE_ID);
        order.verify(livrableService).listerLivrables(STAGE_ID);
        order.verify(observationService).listerObservations(STAGE_ID);
    }

    @Test
    void studentSeesExplicitEmptyObservationsState() throws Exception {
        arrangeStudent();
        when(stageRepository.findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));

        mvc.perform(get("/mon-stage/42").session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucune observation")));
    }

    @Test
    void studentWithoutAnAssignedStageSeesTheEmptyState() throws Exception {
        arrangeStudent();
        when(stageRepository.findByEtudiant_IdOrderByDateDebutDesc(STUDENT_ID))
                .thenReturn(List.of());

        mvc.perform(get("/mon-stage").session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Aucun stage ne vous est attribué pour le moment.")));

        verify(stageRepository).findByEtudiant_IdOrderByDateDebutDesc(STUDENT_ID);
        verifyNoInteractions(etapeStageService, livrableService, observationService);
    }

    @Test
    void studentCannotViewAnotherStudentsStageAndNoStageDetailsAreLoaded() throws Exception {
        arrangeStudent();
        when(stageRepository.findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.empty());

        mvc.perform(get("/mon-stage/42").session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isForbidden());

        verify(stageRepository).findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID);
        verifyNoInteractions(etapeStageService, livrableService, observationService);
    }

    @ParameterizedTest
    @EnumSource(value = RoleUtilisateur.class, names = {"ADMIN", "ENSEIGNANT"})
    void adminAndTeacherCannotAccessStudentPortal(RoleUtilisateur role) throws Exception {
        MockHttpSession session = authenticatedSession(role);

        mvc.perform(get("/mon-stage").session(session))
                .andExpect(status().isForbidden());
        mvc.perform(get("/mon-stage/42").session(session))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                etapeStageService,
                livrableService);
    }

    @Test
    void anonymousStudentPortalRequestsRedirectToLogin() throws Exception {
        mvc.perform(get("/mon-stage")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/mon-stage/42")).andExpect(redirectedUrl("/login"));

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                etapeStageService,
                livrableService);
    }

    @Test
    void studentCannotSubmitChangesThroughTheReadOnlyPortal() throws Exception {
        mvc.perform(post("/mon-stage/42/livrables")
                        .session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                etapeStageService,
                livrableService);
    }

    @Test
    void studentCanOpenOwnedStageSubmissionForm() throws Exception {
        arrangeStudent();
        when(stageRepository.findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));

        mvc.perform(get("/mon-stage/42/livrables/nouveau")
                        .session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "action=\"/mon-stage/42/livrables\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("type=\"file\""))));

        verify(stageRepository).findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID);
        verifyNoInteractions(livrableService);
    }

    @Test
    void studentCanSubmitMetadataForTheirOwnedStageWithCsrf() throws Exception {
        arrangeStudent();
        when(stageRepository.verrouillerStageEtudiant(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));
        MockHttpSession session = authenticatedSession(RoleUtilisateur.ETUDIANT);

        mvc.perform(withCsrf(post("/mon-stage/42/livrables"), session)
                        .param("titre", "Rapport final")
                        .param("description", "Lien vers le rapport final"))
                .andExpect(redirectedUrl("/mon-stage/42"));

        verify(stageRepository).verrouillerStageEtudiant(STAGE_ID, STUDENT_ID);
        verify(livrableService).ajouterLivrable(
                eq(STAGE_ID),
                any(LivrableService.LivrableDonnees.class));
    }

    @Test
    void studentCannotSubmitToAnotherStudentsStage() throws Exception {
        arrangeStudent();
        when(stageRepository.verrouillerStageEtudiant(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.empty());
        MockHttpSession session = authenticatedSession(RoleUtilisateur.ETUDIANT);

        mvc.perform(withCsrf(post("/mon-stage/42/livrables"), session)
                        .param("titre", "Rapport interdit")
                        .param("description", "Tentative hors propriété"))
                .andExpect(status().isForbidden());

        verify(stageRepository).verrouillerStageEtudiant(STAGE_ID, STUDENT_ID);
        verifyNoInteractions(livrableService);
    }

    @Test
    void studentSubmissionWithoutCsrfIsRejectedBeforeAuthorizationOrWrite() throws Exception {
        mvc.perform(post("/mon-stage/42/livrables")
                        .session(authenticatedSession(RoleUtilisateur.ETUDIANT))
                        .param("titre", "Rapport")
                        .param("description", "Texte"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                livrableService);
    }

    @Test
    void invalidStudentSubmissionRendersFormErrorsWithoutSaving() throws Exception {
        arrangeStudent();
        when(stageRepository.findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));
        MockHttpSession session = authenticatedSession(RoleUtilisateur.ETUDIANT);

        mvc.perform(withCsrf(post("/mon-stage/42/livrables"), session)
                        .param("titre", " ")
                        .param("description", "")
                        .param("lien", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Le titre est obligatoire")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Une description ou un lien est obligatoire")));

        verify(stageRepository).findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID);
        verifyNoInteractions(livrableService);
    }

    @Test
    void invalidBusinessLinkIsShownAndDoesNotRedirectAsSuccess() throws Exception {
        arrangeStudent();
        when(stageRepository.verrouillerStageEtudiant(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));
        when(stageRepository.findByIdAndEtudiant_Id(STAGE_ID, STUDENT_ID))
                .thenReturn(Optional.of(stage()));
        when(livrableService.ajouterLivrable(eq(STAGE_ID), any(LivrableService.LivrableDonnees.class)))
                .thenThrow(new IllegalArgumentException("Le lien doit utiliser HTTP ou HTTPS"));

        mvc.perform(withCsrf(
                        post("/mon-stage/42/livrables"),
                        authenticatedSession(RoleUtilisateur.ETUDIANT))
                        .param("titre", "Rapport")
                        .param("lien", "ftp://example.test/rapport"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Le lien doit utiliser HTTP ou HTTPS")));

        verify(livrableService).ajouterLivrable(eq(STAGE_ID), any(LivrableService.LivrableDonnees.class));
    }

    @Test
    void adminRetainsExistingLivrableManagementRoutes() throws Exception {
        when(stageService.chercherStage(STAGE_ID)).thenReturn(Optional.of(stage()));
        MockHttpSession session = authenticatedSession(RoleUtilisateur.ADMIN);

        mvc.perform(get("/stages/42/livrables").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Ajouter un livrable")));
        mvc.perform(get("/stages/42/livrables/nouveau").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
        mvc.perform(withCsrf(post("/stages/42/livrables"), session)
                        .param("titre", "Livrable admin")
                        .param("description", "Créé par ADMIN"))
                .andExpect(redirectedUrl("/stages/42/livrables"));

        verify(livrableService).ajouterLivrable(
                eq(STAGE_ID),
                any(LivrableService.LivrableDonnees.class));
    }

    @Test
    void studentAccountWithoutLinkedStudentIsRejected() throws Exception {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(STUDENT_USERNAME);
        utilisateur.setRole(RoleUtilisateur.ETUDIANT);
        utilisateur.setActif(true);
        when(utilisateurRepository.findByUsername(STUDENT_USERNAME))
                .thenReturn(Optional.of(utilisateur));

        mvc.perform(get("/mon-stage").session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(stageRepository, etapeStageService, livrableService);
    }

    @Test
    void inactiveStudentAccountIsRejected() throws Exception {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(STUDENT_USERNAME);
        utilisateur.setRole(RoleUtilisateur.ETUDIANT);
        utilisateur.setActif(false);
        Etudiant etudiant = new Etudiant();
        etudiant.setId(STUDENT_ID);
        utilisateur.setEtudiant(etudiant);
        when(utilisateurRepository.findByUsername(STUDENT_USERNAME))
                .thenReturn(Optional.of(utilisateur));

        mvc.perform(get("/mon-stage").session(authenticatedSession(RoleUtilisateur.ETUDIANT)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(stageRepository, etapeStageService, livrableService);
    }

    private void arrangeStudent() {
        Etudiant etudiant = new Etudiant();
        etudiant.setId(STUDENT_ID);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(STUDENT_USERNAME);
        utilisateur.setRole(RoleUtilisateur.ETUDIANT);
        utilisateur.setActif(true);
        utilisateur.setEtudiant(etudiant);

        when(utilisateurRepository.findByUsername(STUDENT_USERNAME))
                .thenReturn(Optional.of(utilisateur));
    }

    private Stage stage() {
        Stage stage = new Stage();
        stage.setId(STAGE_ID);
        stage.setSujet("Stage personnel");
        stage.setDateDebut(LocalDate.of(2026, 1, 1));
        stage.setDateFin(LocalDate.of(2026, 6, 30));
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise Exemple");
        stage.setEntreprise(entreprise);
        Enseignant enseignant = new Enseignant();
        enseignant.setPrenom("Anne");
        enseignant.setNom("Exemple");
        stage.setEnseignant(enseignant);
        return stage;
    }

    private EtapeStage step() {
        EtapeStage step = new EtapeStage();
        step.setId(7L);
        step.setTitre("Étape de test");
        step.setDescription("Progression");
        step.setOrdre(1);
        step.setStatut(EtapeStage.StatutEtape.EN_COURS);
        return step;
    }

    private Livrable livrable() {
        Livrable livrable = new Livrable();
        livrable.setTitre("Rapport de test");
        livrable.setDescription("Rapport intermédiaire");
        livrable.setLien("https://example.test/rapport");
        livrable.setDateDepot(LocalDateTime.of(2026, 3, 10, 9, 0));
        return livrable;
    }

    private MockHttpSession authenticatedSession(RoleUtilisateur role) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                STUDENT_USERNAME,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                context);
        return session;
    }

    private MockHttpServletRequestBuilder withCsrf(
            MockHttpServletRequestBuilder request,
            MockHttpSession session) throws Exception {
        var loginRequest = mvc.perform(get("/login").session(session))
                .andReturn()
                .getRequest();
        CsrfToken csrf = (CsrfToken) loginRequest.getAttribute(CsrfToken.class.getName());
        return request.session(session).param(csrf.getParameterName(), csrf.getToken());
    }
}
