package tn.iit.gestionstages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tn.iit.gestionstages.config.PostgresTestConfiguration;
import tn.iit.gestionstages.service.EspaceEtudiantService;
import tn.iit.gestionstages.service.LivrableService;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=update",
    "spring.jpa.open-in-view=false",
    "spring.sql.init.mode=never"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SuiviRestPostgresTest {

    private static final String ADMIN = "admin-test";
    private static final String ENSEIGNANT = "enseignant-test";
    private static final String ETUDIANT = "etudiant-test";
    private static final String AUTRE_ENSEIGNANT = "enseignant-sans-stage";
    private static final String AUTRE_ETUDIANT = "etudiant-sans-stage";
    private static final String MOT_DE_PASSE_FICTIF = "fixture-suivi-rest";
    private static final String STAGE = "/api/stages/101";
    private static final String ETAPES = STAGE + "/etapes";
    private static final String REUNIONS = STAGE + "/reunions";
    private static final String OBSERVATIONS = STAGE + "/observations";
    private static final String LIVRABLES = STAGE + "/livrables";
    private static final String PORTAIL_ENS = "/api/enseignant/stages";
    private static final String PORTAIL_ETU = "/api/etudiant/stages";
    private static final String DEPOT = PORTAIL_ETU + "/101/livrables";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JsonMapper json;
    @Autowired private PasswordEncoder encodeur;
    @Autowired private PlatformTransactionManager transactions;
    @Autowired private EspaceEtudiantService espaceEtudiantService;

    @BeforeEach
    void preparerAffectations() {
        jdbc.execute("""
            insert into etudiants (id, matricule, nom, prenom, email) values
                (101, '991101', 'Fictif', 'Camille', 'camille@example.test'),
                (102, '991102', 'Fictif', 'Dominique', 'dominique@example.test');
            insert into enseignants (id, nom, prenom, email) values
                (101, 'Fictif', 'Alex', 'alex@example.test'),
                (102, 'Fictif', 'Sacha', 'sacha@example.test');
            insert into entreprises (id, nom) values (101, 'Entreprise fictive');
            insert into stages (id, sujet, date_debut, date_fin, etudiant_id, enseignant_id, entreprise_id)
            values (101, 'Stage fictif', date '2027-02-01', date '2027-05-31', 101, 101, 101),
                   (102, 'Second stage fictif', date '2027-01-01', date '2027-03-31', 101, 101, 101);
            """);
        String hash = encodeur.encode(MOT_DE_PASSE_FICTIF);
        jdbc.update("""
            insert into utilisateurs (username, password_hash, actif, role, etudiant_id, enseignant_id) values
                (?, ?, true, 'ADMIN', null, null),
                (?, ?, true, 'ENSEIGNANT', null, 101),
                (?, ?, true, 'ETUDIANT', 101, null),
                (?, ?, true, 'ENSEIGNANT', null, 102),
                (?, ?, true, 'ETUDIANT', 102, null)
            """, ADMIN, hash, ENSEIGNANT, hash, ETUDIANT, hash, AUTRE_ENSEIGNANT, hash, AUTRE_ETUDIANT, hash);
    }

    @AfterEach
    void retirerFixtures() {
        jdbc.execute("""
            delete from etapes_stage; delete from livrables; delete from observations;
            delete from reunions; delete from stages; delete from utilisateurs;
            delete from etudiants; delete from enseignants; delete from entreprises;
            """);
    }

    @ParameterizedTest
    @CsvSource({"admin-test, ADMIN", "enseignant-test, ENSEIGNANT", "etudiant-test, ETUDIANT"})
    void exposeUniquementLeNomEtLeRole(String utilisateur, String role) throws Exception {
        var session = connexion(utilisateur);
        mvc.perform(get("/api/me").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$", aMapWithSize(2)))
                .andExpect(jsonPath("$.username").value(utilisateur))
                .andExpect(jsonPath("$.role").value(role));
        jeton(session);
    }

    @Test
    void sessionAnonymeEtDeconnexionGardentLeContrat() throws Exception {
        erreur(mvc.perform(get("/api/me")), 401);
        erreur(mvc.perform(get(PORTAIL_ETU)), 401);
        erreur(mvc.perform(get(OBSERVATIONS)), 401);
        mvc.perform(get("/mon-stage")).andExpect(redirectedUrl("/login"));

        var session = connexion(ETUDIANT);
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        var csrf = jeton(session);
        mvc.perform(post("/logout").session(session).header(csrf.headerName(), csrf.token()))
                .andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
        erreur(mvc.perform(get("/api/me").cookie(new jakarta.servlet.http.Cookie("JSESSIONID", session.getId()))), 401);
    }

    @Test
    void lesPortailsRetournentSeulementLesAffectationsConnectees() throws Exception {
        var enseignant = connexion(ENSEIGNANT);
        var etudiant = connexion(ETUDIANT);
        var autreEnseignant = connexion(AUTRE_ENSEIGNANT);
        var autreEtudiant = connexion(AUTRE_ETUDIANT);
        mvc.perform(get(PORTAIL_ENS).session(enseignant)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].etudiant.matricule").value("991101"));
        mvc.perform(get(PORTAIL_ENS + "/101").session(enseignant)).andExpect(status().isOk())
                .andExpect(jsonPath("$.entreprise.nom").value("Entreprise fictive"));
        mvc.perform(get(PORTAIL_ETU + "/101").session(etudiant)).andExpect(status().isOk())
                .andExpect(jsonPath("$.enseignant.prenom").value("Alex"))
                .andExpect(jsonPath("$.dateFin").value("2027-05-31"));
        mvc.perform(get(PORTAIL_ETU).session(etudiant)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(101));
        mvc.perform(get(PORTAIL_ENS).session(autreEnseignant)).andExpect(content().json("[]"));
        mvc.perform(get(PORTAIL_ETU).session(autreEtudiant).param("etudiantId", "101"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        erreur(mvc.perform(get(PORTAIL_ENS + "/101").session(autreEnseignant)), 403);
        erreur(mvc.perform(get(PORTAIL_ETU + "/101").session(autreEtudiant)), 403);
        erreur(mvc.perform(get(PORTAIL_ETU + "/999").session(etudiant)), 403);
        erreur(mvc.perform(get(PORTAIL_ETU).session(enseignant)), 403);
        erreur(mvc.perform(get(PORTAIL_ENS).session(etudiant)), 403);
    }

    @Test
    void gereLesEtapesSansPouvoirEcraserLeSuiviDepuisLeCrud() throws Exception {
        var admin = connexion(ADMIN);
        var etudiant = connexion(ETUDIANT);
        var enseignant = connexion(ENSEIGNANT);
        String etape = creer(ETAPES, admin, Map.of("titre", "Analyse", "ordre", 1,
                "statut", "VALIDEE", "dateValidation", "2027-01-01", "commentaireAvancement", "injecté"));
        mvc.perform(get(etape).session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("A_FAIRE"))
                .andExpect(jsonPath("$.commentaireAvancement").isEmpty())
                .andExpect(jsonPath("$.dateValidation").isEmpty());
        mvc.perform(get(ETAPES).session(etudiant)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(etape).session(enseignant)).andExpect(status().isOk());
        erreur(mutation(post(ETAPES), admin, Map.of("titre", "Ordre dupliqué", "ordre", 1)), 400);

        long id = id(etape);
        declarer(etudiant, id, "  Analyse révisée  ").andExpect(status().isOk());
        valider(enseignant, id).andExpect(status().isOk());
        mutation(put(etape), admin, Map.of("titre", "Analyse corrigée", "ordre", 2,
                "statut", "A_FAIRE", "dateValidation", "2027-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordre").value(2))
                .andExpect(jsonPath("$.statut").value("VALIDEE"))
                .andExpect(jsonPath("$.commentaireAvancement").value("Analyse révisée"))
                .andExpect(jsonPath("$.dateValidation").value(LocalDate.now().toString()));
        erreur(mutation(delete(STAGE), admin, null), 409);
        mutation(delete(etape), admin, null).andExpect(status().isNoContent());
        erreur(mvc.perform(get(etape).session(admin)), 404);
        erreur(mutation(put(etape), admin, Map.of("titre", "Absent", "ordre", 1)), 404);
    }

    @Test
    void declarationActualisationEtValidationSontPersistees() throws Exception {
        var etudiant = connexion(ETUDIANT);
        var enseignant = connexion(ENSEIGNANT);
        long etape = insererEtape();
        erreur(valider(enseignant, etape), 409);
        declarer(etudiant, etape, "Analyse commencée")
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EN_COURS"));
        declarer(etudiant, etape, "Analyse terminée")
                .andExpect(status().isOk()).andExpect(jsonPath("$.commentaireAvancement").value("Analyse terminée"));
        valider(enseignant, etape).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("VALIDEE"))
                .andExpect(jsonPath("$.dateValidation").value(LocalDate.now().toString()));
        erreur(declarer(etudiant, etape, "Trop tard"), 409);
        erreur(valider(enseignant, etape), 409);
        assertThat(jdbc.queryForMap("""
            select statut, commentaire_avancement, date_validation from etapes_stage where id = ?
            """, etape)).containsEntry("statut", "VALIDEE").containsEntry("commentaire_avancement", "Analyse terminée")
                .containsEntry("date_validation", java.sql.Date.valueOf(LocalDate.now()));
    }

    @Test
    void laGestionDesReunionsRespecteLeStageEtLeRole() throws Exception {
        var enseignant = connexion(ENSEIGNANT);
        var admin = connexion(ADMIN);
        String reunion = creer(REUNIONS, enseignant, reunion("Point d'avancement"));
        mvc.perform(get(REUNIONS).session(enseignant)).andExpect(jsonPath("$[0].sujet").value("Point d'avancement"));
        mvc.perform(get(reunion).session(admin)).andExpect(jsonPath("$.dateReunion").value("2027-03-01T10:30:00"));
        mutation(put(reunion), enseignant, reunion("Bilan"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sujet").value("Bilan"));
        String autreStage = reunion.replace("/101/", "/102/");
        erreur(mvc.perform(get(autreStage).session(admin)), 404);
        erreur(mvc.perform(get(autreStage).session(enseignant)), 403);
        erreur(mutation(put(autreStage), enseignant, reunion("Hors stage")), 403);
        erreur(mutation(delete(autreStage), enseignant, null), 403);
        mutation(delete(reunion), enseignant, null).andExpect(status().isNoContent());
        erreur(mvc.perform(get(reunion).session(admin)), 404);
        assertThat(jdbc.queryForObject("select count(*) from reunions", Long.class)).isZero();
    }

    @Test
    void lesObservationsSontLisiblesEtSeulAdminLesModifie() throws Exception {
        var enseignant = connexion(ENSEIGNANT);
        var etudiant = connexion(ETUDIANT);
        var admin = connexion(ADMIN);
        String observation = creer(OBSERVATIONS, enseignant, observation("Travail régulier"));
        mvc.perform(get(OBSERVATIONS).session(etudiant)).andExpect(jsonPath("$[0].contenu").value("Travail régulier"));
        mvc.perform(get(observation).session(etudiant)).andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.recommandation").value("Continuer"));
        erreur(mutation(put(observation), enseignant, observation("Refus attendu")), 403);
        erreur(mutation(delete(observation), enseignant, null), 403);
        erreur(mutation(post(OBSERVATIONS), etudiant, observation("Refus attendu")), 403);
        erreur(mvc.perform(get(observation.replace("/101/", "/102/")).session(etudiant)), 404);
        mutation(put(observation), admin, observation("Observation corrigée")).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select contenu from observations where id = ?", String.class, id(observation)))
                .isEqualTo("Observation corrigée");
        mutation(delete(observation), admin, null).andExpect(status().isNoContent());
        creer(OBSERVATIONS, admin, observation("Observation administrative"));
    }

    @Test
    void unLivrableEstDeposeParSonProprietaireAvecDateServeur() throws Exception {
        var etudiant = connexion(ETUDIANT);
        var admin = connexion(ADMIN);
        var enseignant = connexion(ENSEIGNANT);
        String livrable = creer(DEPOT, etudiant,
                Map.of("titre", "Rapport", "lien", " HTTPS://example.test/Rapport ", "dateDepot", "2027-01-01T00:00:00"));
        assertThat(livrable).startsWith(LIVRABLES + "/");
        var contenu = mvc.perform(get(livrable).session(etudiant)).andExpect(status().isOk())
                .andExpect(jsonPath("$.lien").value("https://example.test/Rapport"))
                .andReturn().getResponse().getContentAsByteArray();
        String dateDepot = json.readTree(contenu).get("dateDepot").asString();
        assertThat(dateDepot).doesNotStartWith("2027-01-01");
        mvc.perform(get(LIVRABLES).session(etudiant)).andExpect(jsonPath("$.length()").value(1));
        erreur(mvc.perform(get(LIVRABLES).session(enseignant)), 403);
        erreur(mutation(put(livrable), etudiant, Map.of("titre", "Rapport", "description", "Nouvelle version")), 403);
        mutation(put(livrable), admin, Map.of("titre", "Rapport corrigé", "description", "Nouvelle version"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dateDepot").value(dateDepot));
        mutation(delete(livrable), admin, null).andExpect(status().isNoContent());
        creer(LIVRABLES, admin, Map.of("titre", "Rapport administratif", "description", "Texte"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"enseignant-test", "etudiant-test"})
    void lesMutationsAdministrativesRestentInterdites(String utilisateur) throws Exception {
        var session = connexion(utilisateur);
        erreur(mvc.perform(get(STAGE).session(session)), 403);
        erreur(mutation(post("/api/stages"), session, affectation(101)), 403);
        erreur(mutation(put(STAGE), session, affectation(101)), 403);
        erreur(mutation(delete(STAGE), session, null), 403);
        erreur(mutation(post(ETAPES), session, Map.of("titre", "Étape", "ordre", 1)), 403);
        erreur(mutation(put(ETAPES + "/1"), session, Map.of("titre", "Étape", "ordre", 1)), 403);
        erreur(mutation(delete(ETAPES + "/1"), session, null), 403);
        erreur(mutation(post(LIVRABLES), session, Map.of("titre", "Rapport", "description", "Texte")), 403);
    }

    @Test
    void stageEtrangerEtSousRessourcesIncoherentesSontRefuses() throws Exception {
        var admin = connexion(ADMIN);
        var etudiant = connexion(ETUDIANT);
        var enseignant = connexion(ENSEIGNANT);
        var autreEtudiant = connexion(AUTRE_ETUDIANT);
        var autreEnseignant = connexion(AUTRE_ENSEIGNANT);
        long etape = insererEtape();
        erreur(mutation(post(PORTAIL_ETU + "/102/etapes/" + etape + "/declarer"), etudiant, commentaire("Texte")), 403);
        erreur(mutation(post(PORTAIL_ENS + "/102/etapes/" + etape + "/valider"), enseignant, null), 403);
        erreur(mvc.perform(get("/api/stages/102/etapes/" + etape).session(admin)), 404);
        erreur(mvc.perform(get(ETAPES).session(autreEnseignant)), 403);
        erreur(mvc.perform(get(OBSERVATIONS).session(autreEtudiant)), 403);
        erreur(mutation(post(OBSERVATIONS), autreEnseignant, observation("Texte")), 403);
        erreur(mutation(post(REUNIONS), autreEnseignant, reunion("Point")), 403);
        erreur(mutation(post(REUNIONS), etudiant, reunion("Point")), 403);
        erreur(mutation(post(DEPOT), autreEtudiant, Map.of("titre", "Rapport", "description", "Texte")), 403);
        erreur(mutation(post(declaration(etape)), enseignant, commentaire("Texte")), 403);
        erreur(valider(etudiant, etape), 403);
    }

    @Test
    void requiertUnJetonCsrfDeLaMemeSession() throws Exception {
        var etudiant = connexion(ETUDIANT);
        var autreSession = connexion(ETUDIANT);
        long etape = insererEtape();
        erreur(mvc.perform(post(declaration(etape)).session(etudiant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"commentaire\":\"Texte\"}")), 403);
        var jetonExterne = jeton(autreSession);
        erreur(mvc.perform(post(declaration(etape)).session(etudiant)
                .header(jetonExterne.headerName(), jetonExterne.token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"commentaire\":\"Texte\"}")), 403);
        declarer(etudiant, etape, "Texte").andExpect(status().isOk());
    }

    @Test
    void lesDonneesInvalidesProduisentDesErreursJson() throws Exception {
        var admin = connexion(ADMIN);
        var etudiant = connexion(ETUDIANT);
        long etape = insererEtape();
        erreur(mutation(post(ETAPES), admin, Map.of("titre", "A".repeat(256), "ordre", 1)), 400);
        erreur(mutation(post(ETAPES), admin, Map.of("titre", "Étape", "ordre", 0)), 400);
        erreur(declarer(etudiant, etape, " "), 400);
        erreur(declarer(etudiant, etape, "A".repeat(2001)), 400);
        erreur(mutation(post(REUNIONS), admin, Map.of("sujet", "Point", "dateReunion", "01/03/2027")), 400);
        erreur(mutation(post(OBSERVATIONS), admin, Map.of("contenu", "A".repeat(2001))), 400);
        erreur(mutation(post(DEPOT), etudiant, Map.of("titre", "Rapport", "lien", "ftp://example.test")), 400);
        erreur(mutation(post(DEPOT), etudiant, Map.of("titre", "Rapport", "lien", "https:///rapport")), 400);
        erreur(mutation(post(DEPOT), etudiant, Map.of("titre", "Rapport")), 400);
        erreur(mvc.perform(get("/api/stages/abc/etapes").session(admin)), 400);
        erreur(mvc.perform(get("/api/stages/999/etapes").session(admin)), 404);
    }

    @Test
    void protegeLeSuiviDansLesSessionsDejaActivesLorsDUnChangementDAffectation() throws Exception {
        var admin = connexion(ADMIN);
        var etudiant = connexion(ETUDIANT);
        var enseignant = connexion(ENSEIGNANT);
        var autreEtudiant = connexion(AUTRE_ETUDIANT);
        var autreEnseignant = connexion(AUTRE_ENSEIGNANT);
        long etape = insererEtape();
        declarer(etudiant, etape, "Avancement conservé").andExpect(status().isOk());
        erreur(mutation(put(STAGE), admin, affectation(102)), 409);
        erreur(declarer(autreEtudiant, etape, "Étudiant non affecté"), 403);
        erreur(mvc.perform(get(PORTAIL_ETU + "/101").session(autreEtudiant)), 403);
        erreur(mvc.perform(get(ETAPES + "/" + etape).session(autreEtudiant)), 403);
        mvc.perform(get(ETAPES + "/" + etape).session(etudiant)).andExpect(status().isOk())
                .andExpect(jsonPath("$.commentaireAvancement").value("Avancement conservé"));

        var changementEncadrant = new HashMap<>(affectation(102));
        changementEncadrant.put("etudiantId", 101);
        mutation(put(STAGE), admin, changementEncadrant).andExpect(status().isOk());
        erreur(valider(enseignant, etape), 403);
        erreur(mvc.perform(get(REUNIONS).session(enseignant)), 403);
        mvc.perform(get(PORTAIL_ENS + "/101").session(autreEnseignant)).andExpect(status().isOk());
        valider(autreEnseignant, etape).andExpect(status().isOk())
                .andExpect(jsonPath("$.commentaireAvancement").value("Avancement conservé"));
    }

    @Test
    void uneReaffectationSansSuiviPrendEffetDansLesSessionsDejaActives() throws Exception {
        var etudiant = connexion(ETUDIANT);
        var autreEtudiant = connexion(AUTRE_ETUDIANT);
        mvc.perform(get(PORTAIL_ETU + "/101").session(etudiant)).andExpect(status().isOk());
        erreur(mvc.perform(get(PORTAIL_ETU + "/101").session(autreEtudiant)), 403);

        mutation(put(STAGE), connexion(ADMIN), affectation(102)).andExpect(status().isOk());

        erreur(mvc.perform(get(PORTAIL_ETU + "/101").session(etudiant)), 403);
        mvc.perform(get(PORTAIL_ETU + "/101").session(autreEtudiant)).andExpect(status().isOk());
    }

    @Test
    void unDepotEnCoursEmpecheLaReaffectationDuStage() throws Exception {
        var admin = connexion(ADMIN);
        var livrable = new LivrableService.LivrableDonnees("Rapport concurrent", "Texte du titulaire initial", null);
        erreur(pendantTransaction(() -> espaceEtudiantService.soumettreLivrable(ETUDIANT, 101L, livrable),
                () -> mutation(put(STAGE), admin, affectation(102))), 409);

        assertThat(jdbc.queryForObject("select etudiant_id from stages where id = 101", Long.class)).isEqualTo(101L);
        assertThat(jdbc.queryForObject("select description from livrables where stage_id = 101", String.class))
                .isEqualTo("Texte du titulaire initial");
        erreur(mvc.perform(get(LIVRABLES).session(connexion(AUTRE_ETUDIANT))), 403);
    }

    @Test
    void uneDeclarationConcurrenteAttendPuisRespecteLaValidation() throws Exception {
        var etudiant = connexion(ETUDIANT);
        long etape = insererEtape();
        declarer(etudiant, etape, "Commentaire original").andExpect(status().isOk());
        erreur(pendantTransaction(() -> {
            jdbc.queryForObject("select id from stages where id = 101 for update", Long.class);
            jdbc.update("update etapes_stage set statut = 'VALIDEE', date_validation = current_date where id = ?", etape);
        }, () -> declarer(etudiant, etape, "Modification concurrente")), 409);
        assertThat(jdbc.queryForMap("select commentaire_avancement, date_validation from etapes_stage where id = ?", etape))
                .containsEntry("commentaire_avancement", "Commentaire original")
                .containsEntry("date_validation", java.sql.Date.valueOf(LocalDate.now()));
    }

    @Test
    void uneValidationConcurrenteAttendLaDerniereDeclaration() throws Exception {
        var enseignant = connexion(ENSEIGNANT);
        long etape = insererEtape();
        pendantTransaction(() -> {
            jdbc.queryForObject("select id from stages where id = 101 for update", Long.class);
            jdbc.update("""
                update etapes_stage set statut = 'EN_COURS', commentaire_avancement = 'Annonce concurrente' where id = ?
                """, etape);
        }, () -> valider(enseignant, etape)).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("VALIDEE"))
                .andExpect(jsonPath("$.commentaireAvancement").value("Annonce concurrente"));
    }

    @Test
    void lesEcrituresAttenduesSontRefuseesApresReaffectation() throws Exception {
        var etudiant = connexion(ETUDIANT);
        var enseignant = connexion(ENSEIGNANT);
        erreur(pendantTransaction(() -> jdbc.update("update stages set etudiant_id = 102 where id = 101"),
                () -> mutation(post(DEPOT), etudiant, Map.of("titre", "Rapport", "description", "Texte"))), 403);
        erreur(pendantTransaction(() -> jdbc.update("update stages set enseignant_id = 102 where id = 101"),
                () -> mutation(post(OBSERVATIONS), enseignant, observation("Texte"))), 403);
        assertThat(jdbc.queryForObject("select count(*) from livrables", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from observations", Long.class)).isZero();
    }

    @Test
    void uneSuppressionConcurrenteNeRecreeNiStageNiLivrable() throws Exception {
        var admin = connexion(ADMIN);
        var etudiant = connexion(ETUDIANT);
        erreur(pendantTransaction(() -> jdbc.update("delete from stages where id = 101"),
                () -> mutation(post(DEPOT), etudiant, Map.of("titre", "Rapport", "description", "Texte"))), 403);
        erreur(mutation(post(OBSERVATIONS), admin, observation("Texte")), 404);
        assertThat(jdbc.queryForObject("select count(*) from stages where id = 101", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from livrables", Long.class)).isZero();
    }

    @Test
    void unLivrableConcurrentEmpecheLaSuppressionDuStage() throws Exception {
        var admin = connexion(ADMIN);
        erreur(pendantTransaction(() -> {
            jdbc.queryForObject("select id from stages where id = 101 for update", Long.class);
            jdbc.update("""
                insert into livrables (titre, description, date_depot, stage_id)
                values ('Rapport', 'Texte', current_timestamp, 101)
                """);
        }, () -> mutation(delete(STAGE), admin, null)), 409);
        assertThat(jdbc.queryForObject("select count(*) from livrables where stage_id = 101", Long.class)).isEqualTo(1);
    }

    private ResultActions pendantTransaction(Runnable modification, Callable<ResultActions> appel) throws Exception {
        var executant = Executors.newSingleThreadExecutor();
        try {
            var resultat = new TransactionTemplate(transactions).execute(ignored -> {
                modification.run();
                var requete = executant.submit(appel);
                long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                boolean enAttente = false;
                while (!requete.isDone() && System.nanoTime() < limite) {
                    jdbc.execute("select pg_stat_clear_snapshot()");
                    enAttente = Boolean.TRUE.equals(jdbc.queryForObject("""
                        select exists (select 1 from pg_stat_activity
                        where datname = current_database() and pg_backend_pid() = any(pg_blocking_pids(pid)))
                        """, Boolean.class));
                    if (enAttente) {
                        break;
                    }
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(25));
                }
                assertThat(enAttente).as("la requête attend le verrou PostgreSQL détenu par le test").isTrue();
                return requete;
            });
            return resultat.get(10, TimeUnit.SECONDS);
        } finally {
            executant.shutdownNow();
        }
    }

    private MockHttpSession connexion(String utilisateur) throws Exception {
        var formulaire = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn().getRequest();
        var jeton = (CsrfToken) formulaire.getAttribute(CsrfToken.class.getName());
        var connexion = mvc.perform(post("/login").session((MockHttpSession) formulaire.getSession())
                .param("username", utilisateur).param("password", MOT_DE_PASSE_FICTIF)
                .param(jeton.getParameterName(), jeton.getToken())).andExpect(redirectedUrl("/dashboard"));
        return (MockHttpSession) connexion.andReturn().getRequest().getSession(false);
    }

    private record Jeton(String headerName, String token) {
    }

    private Jeton jeton(MockHttpSession session) throws Exception {
        var reponse = mvc.perform(get("/api/session/csrf").session(session)).andExpect(status().isOk())
                .andReturn().getResponse();
        return json.readValue(reponse.getContentAsByteArray(), Jeton.class);
    }

    private ResultActions mutation(MockHttpServletRequestBuilder requete, MockHttpSession session,
            Map<String, Object> donnees) throws Exception {
        var csrf = jeton(session);
        requete.session(session).header(csrf.headerName(), csrf.token());
        if (donnees != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(donnees));
        }
        return mvc.perform(requete);
    }

    private void erreur(ResultActions resultat, int code) throws Exception {
        resultat.andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    private String creer(String url, MockHttpSession utilisateur, Map<String, Object> donnees) throws Exception {
        String adresse = mutation(post(url), utilisateur, donnees).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber()).andReturn().getResponse().getHeader("Location");
        assertThat(adresse).startsWith(STAGE + "/");
        return adresse;
    }

    private long insererEtape() {
        return jdbc.queryForObject("""
            insert into etapes_stage (titre, ordre, statut, stage_id) values ('Analyse', 1, 'A_FAIRE', 101) returning id
            """, Long.class);
    }

    private String declaration(long etape) {
        return PORTAIL_ETU + "/101/etapes/" + etape + "/declarer";
    }

    private ResultActions declarer(MockHttpSession session, long etape, String texte) throws Exception {
        return mutation(post(declaration(etape)), session, commentaire(texte));
    }

    private ResultActions valider(MockHttpSession session, long etape) throws Exception {
        return mutation(post(PORTAIL_ENS + "/101/etapes/" + etape + "/valider"), session, null);
    }

    private long id(String url) {
        return Long.parseLong(url.substring(url.lastIndexOf('/') + 1));
    }

    private Map<String, Object> commentaire(String commentaire) {
        return Map.of("commentaire", commentaire);
    }

    private Map<String, Object> reunion(String sujet) {
        return Map.of("sujet", sujet, "dateReunion", "2027-03-01T10:30:00", "compteRendu", "Bilan du stage");
    }

    private Map<String, Object> observation(String contenu) {
        return Map.of("contenu", contenu, "dateObservation", "2027-03-01T11:00:00", "recommandation", "Continuer");
    }

    private Map<String, Object> affectation(int titulaire) {
        return Map.of("sujet", "Stage fictif", "dateDebut", "2027-02-01", "dateFin", "2027-05-31",
                "etudiantId", titulaire, "enseignantId", titulaire, "entrepriseId", 101);
    }
}
