package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tn.iit.gestionstages.controller.mvc.DashboardController;
import tn.iit.gestionstages.controller.mvc.EtudiantMvcController;
import tn.iit.gestionstages.controller.mvc.LoginController;
import tn.iit.gestionstages.controller.mvc.MesStagesMvcController;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.DashboardService;
import tn.iit.gestionstages.service.EtudiantService;
import tn.iit.gestionstages.service.MesStagesService;

@WebMvcTest({LoginController.class, DashboardController.class, EtudiantMvcController.class, MesStagesMvcController.class})
@Import(SecurityConfig.class)
class SecurityConfigTest {
    private static final String USERNAME = "compte-test";
    private final String password = UUID.randomUUID().toString();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder encoder;

    @MockitoBean private tn.iit.gestionstages.service.CompteService comptes;
    @MockitoBean
    private UtilisateurRepository utilisateurs;

    @MockitoBean
    private DashboardService dashboard;

    @MockitoBean
    private EtudiantService etudiants;

    @MockitoBean
    private MesStagesService mesStages;

    @ParameterizedTest
    @EnumSource(RoleUtilisateur.class)
    void authentifieChaqueRoleEtAutoriseLeDashboard(RoleUtilisateur role) throws Exception {
        MockHttpSession session = ouvrirSession(role);
        if (role == RoleUtilisateur.ADMIN) {
            when(dashboard.statistiques()).thenReturn(Map.of(
                    "etudiants", 0L, "enseignants", 0L, "entreprises", 0L, "stages", 0L,
                    "reunions", 0L, "observations", 0L, "etapes", 0L, "livrables", 0L));
        }

        var context = (SecurityContext) session.getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        assertThat(context.getAuthentication().getAuthorities())
                .extracting(GrantedAuthority::getAuthority).contains("ROLE_" + role.name());
        var response = mvc.perform(get("/dashboard").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String html = response.getResponse().getContentAsString();
        if (role == RoleUtilisateur.ETUDIANT) {
            assertThat(html)
                    .contains("href=\"/mon-stage\"")
                    .doesNotContain("href=\"/etudiants\"", "href=\"/stages/nouveau\"");
            verifyNoInteractions(dashboard);
        } else if (role == RoleUtilisateur.ENSEIGNANT) {
            assertThat(html)
                    .contains("href=\"/mes-stages\"")
                    .doesNotContain("href=\"/etudiants\"", "href=\"/stages/nouveau\"");
            verifyNoInteractions(dashboard);
        } else {
            assertThat(html)
                    .contains("href=\"/etudiants\"", "href=\"/stages/nouveau\"")
                    .doesNotContain("href=\"/mon-stage\"", "href=\"/mes-stages\"");
            verify(dashboard).statistiques();
        }
        verify(utilisateurs).findByUsername(USERNAME);
    }

    @Test
    void enseignantAccedeAMesStagesAvecSonIdentiteAuthentifiee() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ENSEIGNANT);
        Stage stage = new Stage();
        stage.setId(42L);
        stage.setSujet("Stage assigné");
        Etudiant etudiant = new Etudiant();
        etudiant.setPrenom("Alice");
        etudiant.setNom("Exemple");
        etudiant.setMatricule("001234");
        stage.setEtudiant(etudiant);
        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise Exemple");
        stage.setEntreprise(entreprise);
        when(mesStages.getStagesEnseignant(USERNAME)).thenReturn(List.of(stage));

        var response = mvc.perform(get("/mes-stages").session(session)
                .param("username", "autre-utilisateur")
                .param("enseignantId", "3"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(response.getResponse().getContentAsString())
                .contains("/stages/42/reunions", "/stages/42/observations",
                        "Alice Exemple", "001234", "Stage assigné", "Entreprise Exemple");
        verify(mesStages).getStagesEnseignant(USERNAME);
    }

    @ParameterizedTest
    @EnumSource(value = RoleUtilisateur.class, names = {"ETUDIANT", "ADMIN"})
    void refuseMesStagesAuxEtudiantsEtAdmins(RoleUtilisateur role) throws Exception {
        MockHttpSession session = ouvrirSession(role);

        mvc.perform(get("/mes-stages").session(session))
                .andExpect(status().isForbidden());

        verifyNoInteractions(mesStages);
    }

    @Test
    void redirigeUnAnonymeVersLaConnexionPourMesStages() throws Exception {
        mvc.perform(get("/mes-stages")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(mesStages);
    }

    @Test
    void adminPeutUtiliserLesRoutesCrud() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        when(etudiants.chercherEtudiant(7L)).thenReturn(Optional.of(new Etudiant()));

        mvc.perform(get("/etudiants").session(session)).andExpect(status().isOk());
        mvc.perform(get("/etudiants/nouveau").session(session)).andExpect(status().isOk());
        mvc.perform(get("/etudiants/7/modifier").session(session)).andExpect(status().isOk());
        String secret = UUID.randomUUID().toString();
        mvc.perform(formulaireEtudiant(post("/etudiants"), session).param("motDePasse", secret)
                .param("confirmationMotDePasse", secret)).andExpect(redirectedUrl("/etudiants"));
        mvc.perform(formulaireEtudiant(post("/etudiants/7/modifier"), session))
                .andExpect(redirectedUrl("/etudiants"));
        mvc.perform(avecCsrf(post("/etudiants/7/supprimer"), session)).andExpect(redirectedUrl("/etudiants"));

        verify(comptes).ajouterEtudiant(any(Etudiant.class), eq(secret), eq(secret));
        verify(comptes).modifierEtudiant(eq(7L), any(Etudiant.class));
        verify(comptes).supprimerEtudiant(7L, false);
    }

    @ParameterizedTest
    @EnumSource(value = RoleUtilisateur.class, names = {"ENSEIGNANT", "ETUDIANT"})
    void refuseLesRoutesAdminAuxAutresRoles(RoleUtilisateur role) throws Exception {
        MockHttpSession session = ouvrirSession(role);

        mvc.perform(get("/etudiants").session(session)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(post("/etudiants/7/supprimer"), session)).andExpect(status().isForbidden());
        verifyNoInteractions(etudiants, comptes);
    }

    @Test
    void refuseUnMotDePasseIncorrect() throws Exception {
        compte(RoleUtilisateur.ADMIN, true);
        login(new MockHttpSession(), UUID.randomUUID().toString()).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void refuseUnUtilisateurInexistant() throws Exception {
        login(new MockHttpSession(), password).andExpect(redirectedUrl("/login?error"));
        verify(utilisateurs).findByUsername(USERNAME);
    }

    @Test
    void refuseUnCompteInactifAvecLeBonMotDePasse() throws Exception {
        compte(RoleUtilisateur.ADMIN, false);
        login(new MockHttpSession(), password).andExpect(redirectedUrl("/login?error"));
        verify(utilisateurs).findByUsername(USERNAME);
    }

    @Test
    void redirigeUnAnonymeVersLaConnexion() throws Exception {
        mvc.perform(get("/dashboard")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void protegeLaDeconnexionParCsrfEtInvalideLaSession() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(post("/logout"), session)).andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/dashboard")).andExpect(redirectedUrl("/login"));
    }

    private void compte(RoleUtilisateur role, boolean actif) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(USERNAME);
        utilisateur.setRole(role);
        utilisateur.setActif(actif);
        utilisateur.setPasswordHash(encoder.encode(password));
        when(utilisateurs.findByUsername(USERNAME)).thenReturn(Optional.of(utilisateur));
    }

    private MockHttpSession ouvrirSession(RoleUtilisateur role) throws Exception {
        compte(role, true);
        MockHttpSession session = new MockHttpSession();
        login(session, password).andExpect(redirectedUrl("/dashboard"));
        return session;
    }

    private ResultActions login(MockHttpSession session, String suppliedPassword) throws Exception {
        return mvc.perform(avecCsrf(post("/login"), session)
                .param("username", USERNAME).param("password", suppliedPassword));
    }

    private MockHttpServletRequestBuilder avecCsrf(MockHttpServletRequestBuilder request, MockHttpSession session)
            throws Exception {
        var loginRequest = mvc.perform(get("/login").session(session)).andExpect(status().isOk())
                .andReturn().getRequest();
        var csrf = (CsrfToken) loginRequest.getAttribute(CsrfToken.class.getName());
        return request.session(session).param(csrf.getParameterName(), csrf.getToken());
    }

    private MockHttpServletRequestBuilder formulaireEtudiant(MockHttpServletRequestBuilder request,
            MockHttpSession session) throws Exception {
        return avecCsrf(request, session).param("matricule", "001234")
                .param("nom", "Exemple").param("prenom", "Alice").param("email", "alice@example.test");
    }
}
