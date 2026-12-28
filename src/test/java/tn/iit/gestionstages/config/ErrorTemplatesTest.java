package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import jakarta.servlet.ServletContext;
import tn.iit.gestionstages.controller.mvc.HomeController;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
class ErrorTemplatesTest {

    @Autowired
    private TemplateEngine templateEngine;

    @Autowired
    private ServletContext servletContext;

    @MockitoBean
    private UtilisateurRepository utilisateurs;

    @Test
    void rendLesTemplatesErreur403Et404EtGenerique() {
        var webApp = JakartaServletWebApplication.buildApplication(servletContext);
        var exchange = webApp.buildExchange(new MockHttpServletRequest(), new MockHttpServletResponse());
        var ctx = new WebContext(exchange, Locale.FRENCH);
        ctx.setVariable("status", 404);
        ctx.setVariable("message", "");

        String html403 = templateEngine.process("error/403", ctx);
        String html404 = templateEngine.process("error/404", ctx);
        String htmlGeneric = templateEngine.process("error", ctx);

        assertThat(html403)
                .contains("403")
                .contains("error-403.svg")
                .contains("data-sf-theme-toggle");
        assertThat(html404)
                .contains("404")
                .contains("error-404.svg")
                .contains("data-sf-theme-toggle");
        assertThat(htmlGeneric)
                .contains("404")
                .contains("error-404.svg")
                .contains("data-sf-theme-toggle");
    }

    @Test
    void rendLesControlesDePreferencesEtIconesAnimationSurAccueilEtConnexion() {
        var webApp = JakartaServletWebApplication.buildApplication(servletContext);
        var exchange = webApp.buildExchange(new MockHttpServletRequest(), new MockHttpServletResponse());
        var ctx = new WebContext(exchange, Locale.FRENCH);

        String htmlAccueil = templateEngine.process("index", ctx);
        String htmlLogin = templateEngine.process("login", ctx);

        for (String html : java.util.List.of(htmlAccueil, htmlLogin)) {
            assertThat(html)
                    .contains("sf_theme")
                    .contains("sf_motion_paused")
                    .contains("data-sf-theme-toggle")
                    .contains("data-sf-motion-toggle")
                    .contains("data-sf-motion-pause")
                    .contains("data-sf-motion-play");
        }
    }
}
