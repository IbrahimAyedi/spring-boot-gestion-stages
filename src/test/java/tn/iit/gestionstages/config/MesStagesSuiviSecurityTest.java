package tn.iit.gestionstages.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import tn.iit.gestionstages.controller.mvc.SuiviStageMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tn.iit.gestionstages.controller.mvc.ObservationMvcController;
import tn.iit.gestionstages.controller.mvc.ReunionMvcController;
import tn.iit.gestionstages.controller.mvc.LoginController;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.entity.Reunion;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.MesStagesService;
import tn.iit.gestionstages.service.ObservationService;
import tn.iit.gestionstages.service.ReunionService;
import tn.iit.gestionstages.service.StageService;

@WebMvcTest({LoginController.class, ReunionMvcController.class, ObservationMvcController.class})
@Import({SecurityConfig.class, SuiviStageMvc.class, MesStagesService.class})
class MesStagesSuiviSecurityTest {
    private static final Long STAGE_ID = 42L;
    private static final Long TEACHER_ID = 7L;
    private static final Long FOLLOW_UP_ID = 3L;
    private static final String TEACHER_USERNAME = "enseignant-test";

    private static final List<Route> TEACHER_ROUTES = List.of(
            new Route(HttpMethod.GET, "/stages/42/reunions"),
            new Route(HttpMethod.GET, "/stages/42/reunions/nouveau"),
            new Route(HttpMethod.GET, "/stages/42/observations"),
            new Route(HttpMethod.GET, "/stages/42/observations/nouveau"),
            new Route(HttpMethod.POST, "/stages/42/reunions"),
            new Route(HttpMethod.GET, "/stages/42/reunions/3/modifier"),
            new Route(HttpMethod.POST, "/stages/42/reunions/3/modifier"),
            new Route(HttpMethod.POST, "/stages/42/reunions/3/supprimer"),
            new Route(HttpMethod.POST, "/stages/42/observations"));

    private static final List<Route> ADMIN_ONLY_ROUTES = List.of(
            new Route(HttpMethod.GET, "/stages/42/observations/3/modifier"),
            new Route(HttpMethod.POST, "/stages/42/observations/3/modifier"),
            new Route(HttpMethod.POST, "/stages/42/observations/3/supprimer"));

    private static final List<Route> ALL_ROUTES = Stream
            .concat(TEACHER_ROUTES.stream(), ADMIN_ONLY_ROUTES.stream())
            .toList();

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private StageRepository stageRepository;

    @MockitoBean
    private StageService stageService;

    @MockitoBean
    private ReunionService reunionService;

    @MockitoBean
    private ObservationService observationService;

    @Test
    void adminCanUseTrackingAndAdministrativeRoutesForAnyStage() throws Exception {
        arrangeStageAndFollowUps();
        MockHttpSession session = authenticatedSession(RoleUtilisateur.ADMIN, "admin-test");

        for (Route route : ALL_ROUTES) {
            var result = mvc.perform(requestWithCsrf(route, session));
            if (route.method() == HttpMethod.GET) {
                result.andExpect(status().isOk());
            } else {
                result.andExpect(redirectedUrl(collectionPath(route.path())));
            }
        }

        verifyNoInteractions(utilisateurRepository, stageRepository);
    }

    @Test
    void teacherCanUseEveryPermittedOperationOnTheirOwnStage() throws Exception {
        arrangeTeacher(true);
        arrangeStageAndFollowUps();
        MockHttpSession session = authenticatedSession(
                RoleUtilisateur.ENSEIGNANT,
                TEACHER_USERNAME);

        for (Route route : TEACHER_ROUTES) {
            var result = mvc.perform(requestWithCsrf(route, session));
            if (route.method() == HttpMethod.GET) {
                result.andExpect(status().isOk());
            } else {
                result.andExpect(redirectedUrl(collectionPath(route.path())));
            }
        }

        verify(utilisateurRepository, times(TEACHER_ROUTES.size()))
                .findByUsername(TEACHER_USERNAME);
        verify(stageRepository, times(TEACHER_ROUTES.size()))
                .existsByIdAndEnseignant_Id(STAGE_ID, TEACHER_ID);
        verify(stageService, times(TEACHER_ROUTES.size() - 1))
                .chercherStage(STAGE_ID);
        verify(reunionService).listerReunions(STAGE_ID);
        verify(observationService).listerObservations(STAGE_ID);
        verify(reunionService)
                .ajouterReunion(any(Authentication.class), eq(STAGE_ID), any(Reunion.class));
        verify(reunionService).chercherReunion(STAGE_ID, FOLLOW_UP_ID);
        verify(reunionService).modifierReunion(any(Authentication.class), eq(STAGE_ID), eq(FOLLOW_UP_ID),
                any(Reunion.class));
        verify(reunionService).supprimerReunion(any(Authentication.class), eq(STAGE_ID), eq(FOLLOW_UP_ID));
        verify(observationService)
                .ajouterObservation(any(Authentication.class), eq(STAGE_ID), any(Observation.class));
    }

    @Test
    void teacherViewsListsAndCreationFormsWithSafeNavigation() throws Exception {
        arrangeTeacher(true);
        arrangeStageAndFollowUps();
        Reunion reunion = new Reunion();
        reunion.setId(FOLLOW_UP_ID);
        reunion.setSujet("Réunion test");
        reunion.setDateReunion(java.time.LocalDateTime.of(2026, 12, 10, 10, 0));
        reunion.setCompteRendu("Compte rendu test");
        when(reunionService.listerReunions(STAGE_ID)).thenReturn(List.of(reunion));

        Observation observation = new Observation();
        observation.setId(FOLLOW_UP_ID);
        observation.setDateObservation(java.time.LocalDateTime.of(2026, 12, 10, 10, 0));
        observation.setContenu("Observation test");
        observation.setRecommandation("Conseil test");
        when(observationService.listerObservations(STAGE_ID)).thenReturn(List.of(observation));

        MockHttpSession session = authenticatedSession(
                RoleUtilisateur.ENSEIGNANT,
                TEACHER_USERNAME);

        mvc.perform(get("/stages/42/reunions").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/mes-stages\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ajouter une réunion")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Modifier")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Supprimer")));

        mvc.perform(get("/stages/42/observations").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/mes-stages\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ajouter une observation")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Modifier"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Supprimer"))));

        mvc.perform(get("/stages/42/reunions/nouveau").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "action=\"/stages/42/reunions\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/mes-stages\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));

        mvc.perform(get("/stages/42/observations/nouveau").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "action=\"/stages/42/observations\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/mes-stages\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
    }

    @Test
    void adminRetainsModificationAndDeletionControlsAndAdminReturnNavigation() throws Exception {
        arrangeStageAndFollowUps();
        Reunion reunion = new Reunion();
        reunion.setId(FOLLOW_UP_ID);
        reunion.setSujet("Réunion test");
        reunion.setDateReunion(java.time.LocalDateTime.of(2026, 12, 10, 10, 0));
        when(reunionService.listerReunions(STAGE_ID)).thenReturn(List.of(reunion));

        Observation observation = new Observation();
        observation.setId(FOLLOW_UP_ID);
        observation.setDateObservation(java.time.LocalDateTime.of(2026, 12, 10, 10, 0));
        observation.setContenu("Observation test");
        when(observationService.listerObservations(STAGE_ID)).thenReturn(List.of(observation));

        MockHttpSession session = authenticatedSession(RoleUtilisateur.ADMIN, "admin-test");

        mvc.perform(get("/stages/42/reunions").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/stages\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Modifier")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Supprimer")));

        mvc.perform(get("/stages/42/observations").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/stages\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Modifier")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Supprimer")));

        mvc.perform(get("/stages/42/reunions/3/modifier").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/stages\"")));

        mvc.perform(get("/stages/42/observations/3/modifier").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/stages\"")));
    }

    @Test
    void teacherCannotUseAnyTrackingOperationOnAnotherTeachersStage() throws Exception {
        arrangeTeacher(false);
        MockHttpSession session = authenticatedSession(
                RoleUtilisateur.ENSEIGNANT,
                TEACHER_USERNAME);

        for (Route route : TEACHER_ROUTES) {
            mvc.perform(requestWithCsrf(route, session))
                    .andExpect(status().isForbidden());
        }

        verify(utilisateurRepository, times(TEACHER_ROUTES.size()))
                .findByUsername(TEACHER_USERNAME);
        verify(stageRepository, times(TEACHER_ROUTES.size()))
                .existsByIdAndEnseignant_Id(STAGE_ID, TEACHER_ID);
        verifyNoInteractions(stageService, reunionService, observationService);
    }

    @Test
    void teacherCannotModifyOrDeleteObservations() throws Exception {
        MockHttpSession session = authenticatedSession(
                RoleUtilisateur.ENSEIGNANT,
                TEACHER_USERNAME);

        assertDenied(ADMIN_ONLY_ROUTES, session);

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                stageService,
                reunionService,
                observationService);
    }

    @Test
    void studentCannotAccessTeacherOrAdminTrackingRoutes() throws Exception {
        MockHttpSession session = authenticatedSession(
                RoleUtilisateur.ETUDIANT,
                "etudiant-test");

        assertDenied(ALL_ROUTES, session);

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                stageService,
                reunionService,
                observationService);
    }

    @Test
    void anonymousRequestsAreRedirectedToLogin() throws Exception {
        MockHttpSession session = new MockHttpSession();

        for (Route route : ALL_ROUTES) {
            mvc.perform(requestWithCsrf(route, session))
                    .andExpect(redirectedUrl("/login"));
        }

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                stageService,
                reunionService,
                observationService);
    }

    @Test
    void teacherPostsWithoutValidCsrfAreRejectedBeforeControllerAccess() throws Exception {
        MockHttpSession session = authenticatedSession(
                RoleUtilisateur.ENSEIGNANT,
                TEACHER_USERNAME);

        for (Route route : TEACHER_ROUTES) {
            if (route.method() == HttpMethod.POST) {
                mvc.perform(request(route).session(session))
                        .andExpect(status().isForbidden());
            }
        }

        verifyNoInteractions(
                utilisateurRepository,
                stageRepository,
                stageService,
                reunionService,
                observationService);
    }

    private void arrangeTeacher(boolean ownsStage) {
        Enseignant enseignant = new Enseignant();
        enseignant.setId(TEACHER_ID);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(TEACHER_USERNAME);
        utilisateur.setRole(RoleUtilisateur.ENSEIGNANT);
        utilisateur.setActif(true);
        utilisateur.setEnseignant(enseignant);

        when(utilisateurRepository.findByUsername(TEACHER_USERNAME))
                .thenReturn(Optional.of(utilisateur));
        when(stageRepository.existsByIdAndEnseignant_Id(STAGE_ID, TEACHER_ID))
                .thenReturn(ownsStage);
    }

    private void arrangeStageAndFollowUps() {
        Stage stage = new Stage();
        stage.setId(STAGE_ID);
        stage.setSujet("Stage de test");

        when(stageService.chercherStage(STAGE_ID))
                .thenReturn(Optional.of(stage));
        when(reunionService.listerReunions(STAGE_ID))
                .thenReturn(List.of());
        when(observationService.listerObservations(STAGE_ID))
                .thenReturn(List.of());

        Reunion reunion = new Reunion();
        when(reunionService.chercherReunion(STAGE_ID, FOLLOW_UP_ID))
                .thenReturn(reunion);
        Observation observation = new Observation();
        when(observationService.chercherObservation(STAGE_ID, FOLLOW_UP_ID))
                .thenReturn(observation);
    }

    private void assertDenied(List<Route> routes, MockHttpSession session) throws Exception {
        for (Route route : routes) {
            mvc.perform(requestWithCsrf(route, session))
                    .andExpect(status().isForbidden());
        }
    }

    private MockHttpServletRequestBuilder requestWithCsrf(
            Route route,
            MockHttpSession session) throws Exception {

        MockHttpServletRequestBuilder request = request(route).session(session);
        if (route.method() != HttpMethod.POST) {
            return request;
        }

        var loginRequest = mvc.perform(get("/login").session(session))
                .andReturn()
                .getRequest();
        CsrfToken csrf = (CsrfToken) loginRequest.getAttribute(CsrfToken.class.getName());
        return request.param(csrf.getParameterName(), csrf.getToken());
    }

    private MockHttpServletRequestBuilder request(Route route) {
        if (route.method() == HttpMethod.GET) {
            return get(route.path());
        }

        return post(route.path())
                .param("sujet", "Réunion de suivi")
                .param("dateReunion", "2026-12-10T10:00")
                .param("compteRendu", "Compte rendu")
                .param("contenu", "Observation")
                .param("recommandation", "Recommandation")
                .param("dateObservation", "2026-12-10T10:00");
    }

    private MockHttpSession authenticatedSession(
            RoleUtilisateur role,
            String username) {

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                username,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                context);
        return session;
    }

    private String collectionPath(String route) {
        return route.contains("/reunions")
                ? "/stages/" + STAGE_ID + "/reunions"
                : "/stages/" + STAGE_ID + "/observations";
    }

    private record Route(HttpMethod method, String path) {
    }
}
