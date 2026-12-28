package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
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

import tn.iit.gestionstages.controller.mvc.LoginController;
import tn.iit.gestionstages.controller.rest.CsrfRestController;
import tn.iit.gestionstages.controller.rest.EnseignantRestController;
import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.DuplicateResourceException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.EnseignantService;

@WebMvcTest({CsrfRestController.class, EnseignantRestController.class, LoginController.class})
@Import(SecurityConfig.class)
class EnseignantRestControllerTest {

    private static final String USERNAME = "rest-enseignant-admin";
    private static final String VALID_PASSWORD = UUID.randomUUID().toString();
    private static final String SECRET_CREATION = UUID.randomUUID().toString();
    private static final String VALID_ENSEIGNANT = """
            {
              "motDePasse": "%1$s",
              "confirmationMotDePasse": "%1$s",
              "nom": "Trabelsi",
              "prenom": "Sami",
              "email": "sami.trabelsi@example.test",
              "specialite": "Génie Logiciel"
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
    private EnseignantService enseignantService;

    @ParameterizedTest
    @ValueSource(strings = {"/api/enseignants", "/api/enseignants/12"})
    void lectureApiAnonymeExigeUneAuthentification(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());

        verifyNoInteractions(enseignantService, comptes);
    }

    @Test
    void adminPeutListerLesEnseignants() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        Enseignant enseignant = creerEnseignant(12L, "Trabelsi", "Sami", "sami.trabelsi@example.test", "Génie Logiciel");
        when(enseignantService.listerEnseignants()).thenReturn(List.of(enseignant));

        mvc.perform(get("/api/enseignants").session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(12))
                .andExpect(jsonPath("$[0].nom").value("Trabelsi"))
                .andExpect(jsonPath("$[0].prenom").value("Sami"))
                .andExpect(jsonPath("$[0].email").value("sami.trabelsi@example.test"))
                .andExpect(jsonPath("$[0].specialite").value("Génie Logiciel"));

        verify(enseignantService).listerEnseignants();
    }

    @Test
    void adminPeutConsulterUnEnseignantParId() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        Enseignant enseignant = creerEnseignant(12L, "Trabelsi", "Sami", "sami.trabelsi@example.test", "Réseaux");
        when(enseignantService.chercherEnseignant(12L)).thenReturn(Optional.of(enseignant));

        mvc.perform(get("/api/enseignants/12").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.nom").value("Trabelsi"))
                .andExpect(jsonPath("$.prenom").value("Sami"))
                .andExpect(jsonPath("$.email").value("sami.trabelsi@example.test"))
                .andExpect(jsonPath("$.specialite").value("Réseaux"));
    }

    @Test
    void getRetourne404PourUnEnseignantInexistant() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        when(enseignantService.chercherEnseignant(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/enseignants/99").session(session))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Enseignant introuvable avec l'ID : 99"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void adminPeutCreerUnEnseignantValide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.ajouterEnseignant(any(Enseignant.class), any(), any())).thenAnswer(invocation -> {
            Enseignant enseignant = invocation.getArgument(0);
            enseignant.setId(15L);
            return enseignant;
        });

        mvc.perform(post("/api/enseignants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/enseignants/15"))
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.nom").value("Trabelsi"))
                .andExpect(jsonPath("$.prenom").value("Sami"))
                .andExpect(jsonPath("$.email").value("sami.trabelsi@example.test"))
                .andExpect(jsonPath("$.specialite").value("Génie Logiciel"));

        verify(comptes).ajouterEnseignant(any(Enseignant.class), any(), any());
    }

    @Test
    void postRejetteLesChampsObligatoiresEtEmailInvalide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);

        String incomplet = """
                {
                  "nom": "",
                  "prenom": "",
                  "email": "",
                  "specialite": "IA"
                }
                """;
        mvc.perform(post("/api/enseignants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incomplet))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        String emailInvalide = VALID_ENSEIGNANT.replace("sami.trabelsi@example.test", "email-invalide");
        mvc.perform(post("/api/enseignants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emailInvalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));

        verifyNoInteractions(enseignantService, comptes);
    }

    @Test
    void refuseUneSpecialitePlusLongueQueLaColonne() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String payload = VALID_ENSEIGNANT.replace("Génie Logiciel", "x".repeat(256));

        for (MockHttpServletRequestBuilder requete :
                List.of(post("/api/enseignants"), put("/api/enseignants/12"))) {
            mvc.perform(requete.session(session)
                            .header(csrf.headerName(), csrf.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("specialite")));
        }
        verifyNoInteractions(enseignantService, comptes);
    }

    @Test
    void postRetourne409PourEmailEnDoublon() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.ajouterEnseignant(any(Enseignant.class), any(), any()))
                .thenThrow(new DuplicateResourceException("Cet email est déjà utilisé"));

        mvc.perform(post("/api/enseignants")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cet email est déjà utilisé"));
    }

    @Test
    void adminPeutModifierUnEnseignantValide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.modifierEnseignant(eq(12L), any(Enseignant.class))).thenAnswer(invocation -> {
            Enseignant enseignant = invocation.getArgument(1);
            enseignant.setId(12L);
            return enseignant;
        });

        mvc.perform(put("/api/enseignants/12")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.nom").value("Trabelsi"))
                .andExpect(jsonPath("$.prenom").value("Sami"))
                .andExpect(jsonPath("$.email").value("sami.trabelsi@example.test"))
                .andExpect(jsonPath("$.specialite").value("Génie Logiciel"));

        verify(comptes).modifierEnseignant(eq(12L), any(Enseignant.class));
    }

    @Test
    void putRejetteUnPayloadInvalide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String emailInvalide = VALID_ENSEIGNANT.replace("sami.trabelsi@example.test", "invalide");

        mvc.perform(put("/api/enseignants/12")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emailInvalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));

        verifyNoInteractions(enseignantService, comptes);
    }

    @Test
    void putRetourne404PourUnEnseignantInexistant() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.modifierEnseignant(eq(99L), any(Enseignant.class)))
                .thenThrow(new ResourceNotFoundException("Enseignant introuvable"));

        mvc.perform(put("/api/enseignants/99")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Enseignant introuvable"));
    }

    @Test
    void putRetourne409PourEmailEnDoublon() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(comptes.modifierEnseignant(eq(12L), any(Enseignant.class)))
                .thenThrow(new DuplicateResourceException("Cet email est déjà utilisé"));

        mvc.perform(put("/api/enseignants/12")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cet email est déjà utilisé"));
    }

    @Test
    void adminPeutSupprimerUnEnseignantSansRelations() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        doNothing().when(comptes).supprimerEnseignant(12L, false);

        mvc.perform(delete("/api/enseignants/12")
                        .session(session)
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(comptes).supprimerEnseignant(12L, false);
    }

    @Test
    void deleteRetourne404PourUnEnseignantInexistant() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        doThrow(new ResourceNotFoundException("Enseignant introuvable"))
                .when(comptes).supprimerEnseignant(99L, false);

        mvc.perform(delete("/api/enseignants/99")
                        .session(session)
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Enseignant introuvable"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Impossible de supprimer un enseignant affecté à un stage",
        "Impossible de supprimer un enseignant associé à un compte utilisateur"
    })
    void deleteRetourne409EnCasDeConflitDIntegrite(String message) throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        doThrow(new BusinessConflictException(message))
                .when(comptes).supprimerEnseignant(12L, false);

        mvc.perform(delete("/api/enseignants/12")
                        .session(session)
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void refuseMutationsSansJetonCsrfOuAvecJetonInvalide() throws Exception {
        mvc.perform(post("/api/enseignants").contentType(MediaType.APPLICATION_JSON).content(VALID_ENSEIGNANT))
                .andExpect(status().isForbidden());

        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        mvc.perform(post("/api/enseignants")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/enseignants/12")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/enseignants/12")
                        .session(session))
                .andExpect(status().isForbidden());

        CsrfValues csrf = obtenirJetonCsrf(session);
        mvc.perform(post("/api/enseignants")
                        .session(session)
                        .header(csrf.headerName(), "invalid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isForbidden());

        verifyNoInteractions(enseignantService, comptes);
    }

    @ParameterizedTest
    @EnumSource(value = RoleUtilisateur.class, names = {"ENSEIGNANT", "ETUDIANT"})
    void refuseAuxRolesNonAdminLAccesAuxEndpointsEnseignants(RoleUtilisateur role) throws Exception {
        MockHttpSession session = ouvrirSession(role);

        mvc.perform(get("/api/enseignants").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/enseignants/12").session(session)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(post("/api/enseignants"), session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(put("/api/enseignants/12"), session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENSEIGNANT))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(delete("/api/enseignants/12"), session))
                .andExpect(status().isForbidden());

        verifyNoInteractions(enseignantService, comptes);
    }

    private Enseignant creerEnseignant(Long id, String nom, String prenom, String email, String specialite) {
        Enseignant enseignant = new Enseignant();
        enseignant.setId(id);
        enseignant.setNom(nom);
        enseignant.setPrenom(prenom);
        enseignant.setEmail(email);
        enseignant.setSpecialite(specialite);
        return enseignant;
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
                .header(csrf.getHeaderName(), csrf.getToken());
    }

    private CsrfValues obtenirJetonCsrf(MockHttpSession session) throws Exception {
        MvcResult result = mvc.perform(get("/api/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String json = result.getResponse().getContentAsString();
        return new CsrfValues(
                lireChampJson(json, "headerName"),
                lireChampJson(json, "token"));
    }

    private String lireChampJson(String json, String champ) {
        Pattern pattern = Pattern.compile(
                "\"" + Pattern.quote(champ) + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        assertThat(matcher.find()).as("Champ JSON présent : %s", champ).isTrue();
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
