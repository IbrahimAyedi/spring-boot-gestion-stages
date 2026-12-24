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
import tn.iit.gestionstages.controller.rest.EntrepriseRestController;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.exception.BusinessConflictException;
import tn.iit.gestionstages.exception.ResourceNotFoundException;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.EntrepriseService;

@WebMvcTest({CsrfRestController.class, EntrepriseRestController.class, LoginController.class})
@Import(SecurityConfig.class)
class EntrepriseRestControllerTest {

    private static final String USERNAME = "rest-entreprise-admin";
    private static final String VALID_PASSWORD = UUID.randomUUID().toString();
    private static final String VALID_ENTREPRISE = """
            {
              "nom": "Tech Sfax",
              "adresse": "Route de Tunis, Sfax",
              "email": "contact@techsfax.example.test",
              "telephone": "74000000"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UtilisateurRepository utilisateurs;

    @MockitoBean
    private EntrepriseService entrepriseService;

    @ParameterizedTest
    @ValueSource(strings = {"/api/entreprises", "/api/entreprises/21"})
    void lectureApiAnonymeExigeUneAuthentification(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());

        verifyNoInteractions(entrepriseService);
    }

    @Test
    void adminPeutListerLesEntreprises() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        Entreprise entreprise = creerEntreprise(21L, "Tech Sfax", "Route de Tunis", "contact@techsfax.example.test", "74000000");
        when(entrepriseService.listerEntreprises()).thenReturn(List.of(entreprise));

        mvc.perform(get("/api/entreprises").session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].nom").value("Tech Sfax"))
                .andExpect(jsonPath("$[0].adresse").value("Route de Tunis"))
                .andExpect(jsonPath("$[0].email").value("contact@techsfax.example.test"))
                .andExpect(jsonPath("$[0].telephone").value("74000000"));

        verify(entrepriseService).listerEntreprises();
    }

    @Test
    void adminPeutConsulterUneEntrepriseParId() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        Entreprise entreprise = creerEntreprise(21L, "Tech Sfax", "Route de Tunis", "contact@techsfax.example.test", "74000000");
        when(entrepriseService.chercherEntreprise(21L)).thenReturn(Optional.of(entreprise));

        mvc.perform(get("/api/entreprises/21").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.nom").value("Tech Sfax"))
                .andExpect(jsonPath("$.adresse").value("Route de Tunis"))
                .andExpect(jsonPath("$.email").value("contact@techsfax.example.test"))
                .andExpect(jsonPath("$.telephone").value("74000000"));
    }

    @Test
    void getRetourne404PourUneEntrepriseInexistante() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        when(entrepriseService.chercherEntreprise(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/entreprises/99").session(session))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Entreprise introuvable avec l'ID : 99"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void adminPeutCreerUneEntrepriseValide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(entrepriseService.ajouterEntreprise(any(Entreprise.class))).thenAnswer(invocation -> {
            Entreprise entreprise = invocation.getArgument(0);
            entreprise.setId(25L);
            return entreprise;
        });

        mvc.perform(post("/api/entreprises")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/entreprises/25"))
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.nom").value("Tech Sfax"))
                .andExpect(jsonPath("$.adresse").value("Route de Tunis, Sfax"))
                .andExpect(jsonPath("$.email").value("contact@techsfax.example.test"))
                .andExpect(jsonPath("$.telephone").value("74000000"));

        String nomSeulement = """
                {
                  "nom": "Entreprise Minimale"
                }
                """;
        mvc.perform(post("/api/entreprises")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nomSeulement))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/entreprises/25"))
                .andExpect(jsonPath("$.nom").value("Entreprise Minimale"));
    }

    @Test
    void postRejetteNomManquantEtEmailInvalide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);

        String nomVide = """
                {
                  "nom": "",
                  "adresse": "Sfax",
                  "email": "",
                  "telephone": "74000000"
                }
                """;
        mvc.perform(post("/api/entreprises")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nomVide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("nom")));

        String emailInvalide = VALID_ENTREPRISE.replace("contact@techsfax.example.test", "email-invalide");
        mvc.perform(post("/api/entreprises")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emailInvalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));

        verifyNoInteractions(entrepriseService);
    }

    @Test
    void refuseUneAdressePlusLongueQueLaColonne() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String payload = VALID_ENTREPRISE.replace("Route de Tunis, Sfax", "x".repeat(256));

        for (MockHttpServletRequestBuilder requete :
                List.of(post("/api/entreprises"), put("/api/entreprises/21"))) {
            mvc.perform(requete.session(session)
                            .header(csrf.headerName(), csrf.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("adresse")));
        }
        verifyNoInteractions(entrepriseService);
    }

    @Test
    void adminPeutModifierUneEntrepriseValide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(entrepriseService.modifierEntreprise(eq(21L), any(Entreprise.class))).thenAnswer(invocation -> {
            Entreprise entreprise = invocation.getArgument(1);
            entreprise.setId(21L);
            return entreprise;
        });

        mvc.perform(put("/api/entreprises/21")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.nom").value("Tech Sfax"))
                .andExpect(jsonPath("$.adresse").value("Route de Tunis, Sfax"))
                .andExpect(jsonPath("$.email").value("contact@techsfax.example.test"))
                .andExpect(jsonPath("$.telephone").value("74000000"));

        verify(entrepriseService).modifierEntreprise(eq(21L), any(Entreprise.class));
    }

    @Test
    void putRejetteUnPayloadInvalide() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String nomManquant = VALID_ENTREPRISE.replace("Tech Sfax", " ");

        mvc.perform(put("/api/entreprises/21")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nomManquant))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("nom")));

        verifyNoInteractions(entrepriseService);
    }

    @Test
    void putRetourne404PourUneEntrepriseInexistante() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        when(entrepriseService.modifierEntreprise(eq(99L), any(Entreprise.class)))
                .thenThrow(new ResourceNotFoundException("Entreprise introuvable"));

        mvc.perform(put("/api/entreprises/99")
                        .session(session)
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Entreprise introuvable"));
    }

    @Test
    void adminPeutSupprimerUneEntrepriseSansStages() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        doNothing().when(entrepriseService).supprimerEntreprise(21L);

        mvc.perform(delete("/api/entreprises/21")
                        .session(session)
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(entrepriseService).supprimerEntreprise(21L);
    }

    @Test
    void deleteRetourne404PourUneEntrepriseInexistante() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        doThrow(new ResourceNotFoundException("Entreprise introuvable"))
                .when(entrepriseService).supprimerEntreprise(99L);

        mvc.perform(delete("/api/entreprises/99")
                        .session(session)
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Entreprise introuvable"));
    }

    @Test
    void deleteRetourne409EnCasDeConflitDIntegrite() throws Exception {
        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        CsrfValues csrf = obtenirJetonCsrf(session);
        String message = "Impossible de supprimer une entreprise associée à un stage";
        doThrow(new BusinessConflictException(message))
                .when(entrepriseService).supprimerEntreprise(21L);

        mvc.perform(delete("/api/entreprises/21")
                        .session(session)
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void refuseMutationsSansJetonCsrfOuAvecJetonInvalide() throws Exception {
        mvc.perform(post("/api/entreprises").contentType(MediaType.APPLICATION_JSON).content(VALID_ENTREPRISE))
                .andExpect(status().isForbidden());

        MockHttpSession session = ouvrirSession(RoleUtilisateur.ADMIN);
        mvc.perform(post("/api/entreprises")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/entreprises/21")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/entreprises/21")
                        .session(session))
                .andExpect(status().isForbidden());

        CsrfValues csrf = obtenirJetonCsrf(session);
        mvc.perform(post("/api/entreprises")
                        .session(session)
                        .header(csrf.headerName(), "invalid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isForbidden());

        verifyNoInteractions(entrepriseService);
    }

    @ParameterizedTest
    @EnumSource(value = RoleUtilisateur.class, names = {"ENSEIGNANT", "ETUDIANT"})
    void refuseAuxRolesNonAdminLAccesAuxEndpointsEntreprises(RoleUtilisateur role) throws Exception {
        MockHttpSession session = ouvrirSession(role);

        mvc.perform(get("/api/entreprises").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/entreprises/21").session(session)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(post("/api/entreprises"), session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(put("/api/entreprises/21"), session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ENTREPRISE))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(delete("/api/entreprises/21"), session))
                .andExpect(status().isForbidden());

        verifyNoInteractions(entrepriseService);
    }

    private Entreprise creerEntreprise(Long id, String nom, String adresse, String email, String telephone) {
        Entreprise entreprise = new Entreprise();
        entreprise.setId(id);
        entreprise.setNom(nom);
        entreprise.setAdresse(adresse);
        entreprise.setEmail(email);
        entreprise.setTelephone(telephone);
        return entreprise;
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
