package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tn.iit.gestionstages.controller.rest.CsrfRestController;
import tn.iit.gestionstages.controller.rest.EtudiantRestController;
import tn.iit.gestionstages.controller.mvc.LoginController;
import tn.iit.gestionstages.controller.mvc.EtudiantMvcController;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.EtudiantService;

@WebMvcTest({CsrfRestController.class, EtudiantRestController.class, LoginController.class, EtudiantMvcController.class})
@Import(SecurityConfig.class)
class EtudiantRestControllerTest {
    private static final String USERNAME = "csr-test-admin";
    private static final String VALID_PASSWORD = UUID.randomUUID().toString();
    private static final String SECRET_CREATION = UUID.randomUUID().toString();
    private static final String VALID_ETUDIANT = """
            {
              "matricule": "241508",
              "motDePasse": "%1$s",
              "confirmationMotDePasse": "%1$s",
              "nom": "Test",
              "prenom": "Etudiant",
              "email": "csr-test@example.test",
              "filiere": "Informatique"
            }
            """.formatted(SECRET_CREATION);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean private tn.iit.gestionstages.service.CompteService comptes;
    @MockitoBean
    private UtilisateurRepository utilisateurs;

    @MockitoBean
    private EtudiantService etudiantService;

    @Test
    void adminPeutObtenirUnJetonCsrfJson() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);

        MvcResult result = mvc.perform(get("/api/csrf").session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andReturn();

        CsrfValues response = lireValeursCsrf(result.getResponse().getContentAsString());
        assertThat(response.headerName()).isNotBlank();
        assertThat(response.token()).isNotBlank();
        verifyNoInteractions(etudiantService, comptes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/csrf", "/api/etudiants", "/api/etudiants/41"})
    void lectureApiAnonymeExigeUneAuthentification(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());

        verifyNoInteractions(etudiantService, comptes);
    }

    @Test
    void lectureSsrAnonymeRedirigeVersLaConnexion() throws Exception {
        mvc.perform(get("/etudiants"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void adminPeutLireLaListePuisPerdLAccesApresDeconnexion() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        when(etudiantService.listerEtudiants()).thenReturn(List.of());

        mvc.perform(get("/api/etudiants").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        CsrfValues csrf = obtenirJetonCsrf(session);
        mvc.perform(post("/logout").session(session).header(csrf.headerName(), csrf.token()))
                .andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/api/etudiants").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void refuseUneEcritureAnonymeSansJetonCsrf() throws Exception {
        mvc.perform(post("/api/etudiants").contentType(MediaType.APPLICATION_JSON).content(VALID_ETUDIANT))
                .andExpect(status().isForbidden());

        verifyNoInteractions(etudiantService, comptes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"241508", "001234"})
    void adminPeutCreerEtModifierUnMatriculeValide(String matricule) throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.ajouterEtudiant(any(Etudiant.class), any(), any())).thenAnswer(invocation -> {
            Etudiant etudiant = invocation.getArgument(0);
            etudiant.setId(41L);
            return etudiant;
        });
        when(comptes.modifierEtudiant(eq(41L), any(Etudiant.class)))
                .thenAnswer(invocation -> {
                    Etudiant etudiant = invocation.getArgument(1);
                    etudiant.setId(41L);
                    return etudiant;
                });
        String donnees = VALID_ETUDIANT.replace("241508", matricule);

        mvc.perform(post("/api/etudiants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(donnees))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/etudiants/41"))
                .andExpect(jsonPath("$.id").value(41))
                .andExpect(jsonPath("$.matricule").value(matricule));

        mvc.perform(put("/api/etudiants/41")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(donnees))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matricule").value(matricule));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "1234567", "12A456", "", "123 45", " 241508", "12345-", "１２３４５６", "123456\\n"})
    void refuseUnMatriculeInvalideEnPostEtPut(String matricule) throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String donnees = VALID_ETUDIANT.replace("241508", matricule);
        var message = org.hamcrest.Matchers.containsString(matricule.isEmpty()
                ? "Le matricule"
                : "Le matricule doit contenir exactement 6 chiffres");

        for (var requete : new MockHttpServletRequestBuilder[] {
                post("/api/etudiants"), put("/api/etudiants/41")}) {
            mvc.perform(requete.session(session)
                            .header(csrf.headerName(), csrf.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(donnees))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(message));
        }

        verifyNoInteractions(etudiantService, comptes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/etudiants", "/etudiants/41/modifier"})
    void formulaireSsrAfficheUneErreurPourUnMatriculeInvalide(String url) throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);

        mvc.perform(post(url).session(session)
                        .header(csrf.headerName(), csrf.token())
                        .param("matricule", "12345")
                        .param("nom", "Test")
                        .param("prenom", "Etudiant")
                        .param("email", "csr-test@example.test"))
                .andExpect(status().isOk())
                .andExpect(view().name("etudiants/form"))
                .andExpect(model().attributeHasFieldErrorCode("etudiantForm", "matricule", "Pattern"));

        verifyNoInteractions(etudiantService, comptes);
    }

    @Test
    void refusePostSansJetonCsrf() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);

        mvc.perform(post("/api/etudiants")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ETUDIANT))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/etudiants/41")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ETUDIANT))
                .andExpect(status().isForbidden());

        verifyNoInteractions(etudiantService, comptes);
    }

    @Test
    void refusePostAvecJetonCsrfInvalide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);

        mvc.perform(post("/api/etudiants")
                        .session(session)
                        .header(csrf.headerName(), "invalid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ETUDIANT))
                .andExpect(status().isForbidden());

        verifyNoInteractions(etudiantService, comptes);
    }

    @Test
    void rejetteLesChampsObligatoires() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String etudiantIncomplet = """
                {
                  "matricule": "",
                  "nom": "",
                  "prenom": "",
                  "email": "",
                  "filiere": ""
                }
                """;

        mvc.perform(post("/api/etudiants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(etudiantIncomplet))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());

        verifyNoInteractions(etudiantService, comptes);
    }

    @Test
    void rejetteUnEmailInvalide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String etudiantAvecEmailInvalide = VALID_ETUDIANT.replace(
                "csr-test@example.test",
                "email-invalide");

        mvc.perform(post("/api/etudiants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(etudiantAvecEmailInvalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));

        mvc.perform(putJsonAvecCsrf(session, csrf, etudiantAvecEmailInvalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));

        verifyNoInteractions(etudiantService, comptes);
    }

    @Test
    void retourne409PourUnEtudiantEnDoublon() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.ajouterEtudiant(any(Etudiant.class), any(), any()))
                .thenThrow(new DuplicateResourceException("Ce matricule existe déjà"));

        mvc.perform(post("/api/etudiants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ETUDIANT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ce matricule existe déjà"));

        verify(comptes).ajouterEtudiant(any(Etudiant.class), any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ce matricule est déjà utilisé", "Cet email est déjà utilisé"})
    void putRetourne409PourUnDoublon(String message) throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.modifierEtudiant(eq(41L), any(Etudiant.class)))
                .thenThrow(new DuplicateResourceException(message));

        mvc.perform(putJsonAvecCsrf(session, csrf, VALID_ETUDIANT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void putRetourne404PourUnEtudiantInexistant() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String message = "Étudiant introuvable avec l'ID : 41";
        when(comptes.modifierEtudiant(eq(41L), any(Etudiant.class)))
                .thenThrow(new ResourceNotFoundException(message));

        mvc.perform(putJsonAvecCsrf(session, csrf, VALID_ETUDIANT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(message));
    }

    private MockHttpServletRequestBuilder putJsonAvecCsrf(
            MockHttpSession session, CsrfValues csrf, String donnees) {
        return put("/api/etudiants/41").session(session)
                .header(csrf.headerName(), csrf.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(donnees);
    }

    @ParameterizedTest
    @EnumSource(value = RoleUtilisateur.class, names = {"ENSEIGNANT", "ETUDIANT"})
    void refuseAuxRolesNonAdminLAccesAuxEndpointsEtudiants(RoleUtilisateur role) throws Exception {
        MockHttpSession session = ouvrirSession(role);

        mvc.perform(get("/api/csrf").session(session))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/etudiants").session(session))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(post("/api/etudiants"), session))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(put("/api/etudiants/41"), session))
                .andExpect(status().isForbidden());

        verifyNoInteractions(etudiantService, comptes);
    }

    private MockHttpServletRequestBuilder avecCsrf(
            MockHttpServletRequestBuilder requete, MockHttpSession session) throws Exception {
        MvcResult loginResult = mvc.perform(get("/login").session(session))
                .andExpect(status().isOk())
                .andReturn();
        CsrfToken csrf = (CsrfToken) loginResult.getRequest()
                .getAttribute(CsrfToken.class.getName());

        return requete
                .session(session)
                .param(csrf.getParameterName(), csrf.getToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_ETUDIANT);
    }

    private CsrfValues obtenirJetonCsrf(MockHttpSession session) throws Exception {
        MvcResult result = mvc.perform(get("/api/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        return lireValeursCsrf(result.getResponse().getContentAsString());
    }

    private CsrfValues lireValeursCsrf(String json) {
        return new CsrfValues(
                lireChampJson(json, "headerName"),
                lireChampJson(json, "token"));
    }

    private String lireChampJson(String json, String champ) {
        Pattern pattern = Pattern.compile(
                "\"" + Pattern.quote(champ) + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("Champ JSON absent : " + champ);
        }
        return matcher.group(1);
    }

    private MockHttpSession ouvrirSession(RoleUtilisateur role) throws Exception {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(USERNAME);
        utilisateur.setPasswordHash(passwordEncoder.encode(VALID_PASSWORD));
        utilisateur.setRole(role);
        utilisateur.setActif(true);
        when(utilisateurs.findByUsername(USERNAME)).thenReturn(Optional.of(utilisateur));

        MockHttpSession session = new MockHttpSession();
        MvcResult loginResult = mvc.perform(get("/login").session(session))
                .andExpect(status().isOk())
                .andReturn();
        CsrfToken csrf = (CsrfToken) loginResult.getRequest()
                .getAttribute(CsrfToken.class.getName());

        mvc.perform(post("/login")
                        .session(session)
                        .param(csrf.getParameterName(), csrf.getToken())
                        .param("username", USERNAME)
                        .param("password", VALID_PASSWORD))
                .andExpect(redirectedUrl("/dashboard"));

        return session;
    }

    private record CsrfValues(String headerName, String token) {
    }
}
