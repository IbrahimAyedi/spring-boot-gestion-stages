package tn.iit.gestionstages;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import tn.iit.gestionstages.config.PostgresTestConfiguration;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.jpa.open-in-view=false",
        "spring.sql.init.mode=never"
    }
)
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LoginTomcatPostgresTest {

    private static final Pattern MOTIF_CSRF = Pattern.compile(
        "<input[^>]*name=\"_csrf\"[^>]*value=\"([^\"]+)\""
    );

    private static final String ADMIN = "admin-tomcat-test";
    private final String motDePasse = "Test-" + UUID.randomUUID();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    @BeforeEach
    void insererCompteTest() {
        jdbc.update("""
            insert into utilisateurs (username, password_hash, actif, role, etudiant_id, enseignant_id)
            values (?, ?, true, 'ADMIN', null, null)
            """, ADMIN, encoder.encode(motDePasse));
    }

    @AfterEach
    void nettoyer() {
        jdbc.execute("""
            delete from etapes_stage; delete from livrables; delete from observations;
            delete from reunions; delete from stages; delete from utilisateurs;
            delete from etudiants; delete from enseignants; delete from entreprises;
            """);
    }

    @Test
    void premiereRequeteLoginSansCookieRendLeFormulaireCompletEtAutoriseLeCycleComplet() throws Exception {
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        HttpClient client = HttpClient.newBuilder()
            .cookieHandler(cookies)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

        // 1. Premier GET /login depuis une session totalement vierge (sans aucun cookie).
        HttpResponse<String> loginPage = client.send(
            HttpRequest.newBuilder(uri("/login")).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertThat(loginPage.statusCode()).isEqualTo(200);
        assertThat(loginPage.headers().allValues("Set-Cookie"))
            .anyMatch(header -> header.contains("JSESSIONID="));
        assertThat(loginPage.body())
            .contains("<form method=\"post\" action=\"/login\"")
            .contains("name=\"username\"")
            .contains("name=\"password\"")
            .contains("name=\"_csrf\"")
            .contains("</html>");

        String csrfLogin = extraireCsrf(loginPage.body());

        // 2. La protection CSRF reste active sur POST /login et POST /logout.
        HttpResponse<String> sansCsrf = postForm(client, "/login",
            "username=" + enc(ADMIN) + "&password=" + enc(motDePasse));
        assertThat(sansCsrf.statusCode()).isEqualTo(403);

        // 3. Rejet d'un mot de passe incorrect puis rendu complet de /login?error.
        HttpResponse<String> mauvaisMdp = postForm(client, "/login",
            "username=" + enc(ADMIN) + "&password=" + enc("mauvais-secret") + "&_csrf=" + enc(csrfLogin));
        assertThat(mauvaisMdp.statusCode()).isEqualTo(302);
        assertThat(mauvaisMdp.headers().firstValue("Location")).contains("/login?error");

        HttpResponse<String> pageErreur = client.send(
            HttpRequest.newBuilder(uri("/login?error")).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertThat(pageErreur.statusCode()).isEqualTo(200);
        assertThat(pageErreur.body())
            .contains("Nom d'utilisateur ou mot de passe incorrect.")
            .contains("</html>");
        String csrfApresErreur = extraireCsrf(pageErreur.body());

        // 4. Connexion valide -> /dashboard HTTP 200.
        HttpResponse<String> connexionOk = postForm(client, "/login",
            "username=" + enc(ADMIN) + "&password=" + enc(motDePasse) + "&_csrf=" + enc(csrfApresErreur));
        assertThat(connexionOk.statusCode()).isEqualTo(302);
        assertThat(connexionOk.headers().firstValue("Location")).contains("/dashboard");

        HttpResponse<String> dashboard = client.send(
            HttpRequest.newBuilder(uri("/dashboard")).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertThat(dashboard.statusCode()).isEqualTo(200);
        assertThat(dashboard.body())
            .contains("Tableau de bord — StageFlow")
            .contains("href=\"/etudiants\"")
            .contains("action=\"/logout\"")
            .contains("</html>");
        HttpResponse<String> me = client.send(
            HttpRequest.newBuilder(uri("/api/me")).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.body()).contains(ADMIN);
        String csrfDashboard = extraireCsrf(dashboard.body());

        // 5. Déconnexion sans CSRF refusée, puis avec CSRF -> /login?logout avec nouveau jeton valide.
        HttpResponse<String> logoutSansCsrf = postForm(client, "/logout", "");
        assertThat(logoutSansCsrf.statusCode()).isEqualTo(403);

        HttpResponse<String> logoutOk = postForm(client, "/logout", "_csrf=" + enc(csrfDashboard));
        assertThat(logoutOk.statusCode()).isEqualTo(302);
        assertThat(logoutOk.headers().firstValue("Location")).contains("/login?logout");

        HttpResponse<String> apresLogout = client.send(
            HttpRequest.newBuilder(uri("/login?logout")).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertThat(apresLogout.statusCode()).isEqualTo(200);
        assertThat(apresLogout.body())
            .contains("Déconnexion effectuée avec succès.")
            .contains("<form method=\"post\" action=\"/login\"")
            .contains("</html>");

        // 6. Nouvelle connexion possible immédiatement après déconnexion.
        String csrfReconnexion = extraireCsrf(apresLogout.body());
        HttpResponse<String> reconnexion = postForm(client, "/login",
            "username=" + enc(ADMIN) + "&password=" + enc(motDePasse) + "&_csrf=" + enc(csrfReconnexion));
        assertThat(reconnexion.statusCode()).isEqualTo(302);
        assertThat(reconnexion.headers().firstValue("Location")).contains("/dashboard");
    }

    private HttpResponse<String> postForm(HttpClient client, String path, String body) throws Exception {
        return client.send(
            HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private static String extraireCsrf(String html) {
        Matcher matcher = MOTIF_CSRF.matcher(html);
        assertThat(matcher.find()).as("Jeton _csrf absent du HTML rendu").isTrue();
        return matcher.group(1);
    }

    private static String enc(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }
}
