package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tn.iit.gestionstages.controller.mvc.CsrNavigationAdvice;
import tn.iit.gestionstages.controller.mvc.DashboardController;
import tn.iit.gestionstages.controller.mvc.EtudiantMvcController;
import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.DashboardService;
import tn.iit.gestionstages.service.EtudiantService;

class CsrNavigationTest {

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "//evil.example/admin", "javascript:alert(1)", "ftp://example.test/admin"})
    void refuseUneUrlCsrNonSure(String urlInvalide) {
        assertThatThrownBy(() -> new CsrNavigationAdvice(urlInvalide))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void accepteCheminRelatifEtUrlHttpValide() {
        assertThat(new CsrNavigationAdvice("/admin/").csrUrl()).isEqualTo("/admin/");
        assertThat(new CsrNavigationAdvice("http://127.0.0.1:5173/").csrUrl())
                .isEqualTo("http://127.0.0.1:5173/");
    }

    @Nested
    @WebMvcTest({DashboardController.class, EtudiantMvcController.class})
    @Import({SecurityConfig.class, CsrNavigationAdvice.class})
    class DefaultCsrUrlTest {

        @Autowired private MockMvc mvc;
        @MockitoBean private tn.iit.gestionstages.service.CompteService comptes;
        @MockitoBean private UtilisateurRepository utilisateurs;
        @MockitoBean private DashboardService dashboardService;
        @MockitoBean private EtudiantService etudiantService;

        @Test
        void utiliseAdminParDefautPourAdminEtMasquePourAutresRoles() throws Exception {
            when(dashboardService.statistiques()).thenReturn(statsVides());

            String adminHtml = mvc.perform(get("/dashboard").session(session("ADMIN")))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(occurrences(adminHtml, "href=\"/admin/\"")).isEqualTo(3);

            for (String role : List.of("ENSEIGNANT", "ETUDIANT")) {
                String html = mvc.perform(get("/dashboard").session(session(role)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString();
                assertThat(html).doesNotContain("/admin/");
            }
        }
    }

    @Nested
    @WebMvcTest({DashboardController.class, EtudiantMvcController.class})
    @Import({SecurityConfig.class, CsrNavigationAdvice.class})
    @TestPropertySource(properties = "app.csr.url=http://127.0.0.1:5173/")
    class LocalCsrUrlTest {

        @Autowired private MockMvc mvc;
        @MockitoBean private tn.iit.gestionstages.service.CompteService comptes;
        @MockitoBean private UtilisateurRepository utilisateurs;
        @MockitoBean private DashboardService dashboardService;
        @MockitoBean private EtudiantService etudiantService;

        @Test
        void utiliseUrlLocaleConfigureeDansDashboardEtLayoutGestion() throws Exception {
            when(dashboardService.statistiques()).thenReturn(statsVides());
            when(etudiantService.listerEtudiants()).thenReturn(List.of());
            var admin = session("ADMIN");

            String dashboardHtml = mvc.perform(get("/dashboard").session(admin))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(occurrences(dashboardHtml, "href=\"http://127.0.0.1:5173/\"")).isEqualTo(3);
            assertThat(dashboardHtml).doesNotContain("href=\"/admin/\"");

            String etudiantsHtml = mvc.perform(get("/etudiants").session(admin))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(occurrences(etudiantsHtml, "href=\"http://127.0.0.1:5173/\"")).isEqualTo(2);
            assertThat(etudiantsHtml).doesNotContain("href=\"/admin/\"");
        }
    }

    private static Map<String, Long> statsVides() {
        return Map.of("etudiants", 0L, "enseignants", 0L, "entreprises", 0L, "stages", 0L,
                "reunions", 0L, "observations", 0L, "etapes", 0L, "livrables", 0L);
    }

    private static int occurrences(String texte, String motif) {
        int count = 0;
        int index = 0;
        while ((index = texte.indexOf(motif, index)) >= 0) {
            count++;
            index += motif.length();
        }
        return count;
    }

    private static MockHttpSession session(String role) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                "test-user", null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }
}
