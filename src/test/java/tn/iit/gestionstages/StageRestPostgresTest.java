package tn.iit.gestionstages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tn.iit.gestionstages.config.PostgresTestConfiguration;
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
class StageRestPostgresTest {

    private static final String API = "/api/stages";
    private static final String STATS = "/api/statistiques";
    private static final List<String> TABLES_SUIVI = List.of("etapes_stage", "livrables", "observations", "reunions");
    private static final String CONFLIT_REAFFECTATION =
            "Impossible de changer l'étudiant d'un stage comportant déjà un suivi pédagogique.";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JsonMapper json;
    @Autowired private PlatformTransactionManager transactions;

    private MockHttpSession admin;

    @BeforeEach
    void preparerAffectations() {
        jdbc.execute("""
            insert into etudiants (id, matricule, nom, prenom, email) values
                (101, '991101', 'Test', 'Camille', 'camille@example.test'),
                (102, '991102', 'Test', 'Dominique', 'dominique@example.test');
            insert into enseignants (id, nom, prenom, email) values
                (101, 'Test', 'Alex', 'alex@example.test'),
                (102, 'Test', 'Sacha', 'sacha@example.test');
            insert into entreprises (id, nom) values (101, 'Entreprise Alpha'), (102, 'Entreprise Beta');
            insert into utilisateurs (username, password_hash, actif, role, etudiant_id, enseignant_id) values
                ('etudiant-alpha', 'fixture', true, 'ETUDIANT', 101, null),
                ('etudiant-beta', 'fixture', true, 'ETUDIANT', 102, null),
                ('enseignant-alpha', 'fixture', true, 'ENSEIGNANT', null, 101),
                ('enseignant-beta', 'fixture', true, 'ENSEIGNANT', null, 102);
            """);
        admin = session("admin-test", "ADMIN");
    }

    @AfterEach
    void retirerFixtures() {
        jdbc.execute("""
            delete from etapes_stage; delete from livrables; delete from observations;
            delete from reunions; delete from stages; delete from utilisateurs;
            delete from etudiants; delete from enseignants; delete from entreprises;
            """);
    }

    @Test
    void creeLitModifieEtSupprimeUnStageAvecSesAffectations() throws Exception {
        long ancien = insererStage("Stage précédent", "2026-12-01");
        var creation = mutation(post(API), admin, requete(101)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.sujet").value("Stage de test"))
                .andExpect(jsonPath("$.dateDebut").value("2027-02-01"))
                .andExpect(jsonPath("$.dateFin").value("2027-05-31"))
                .andExpect(jsonPath("$.etudiant.matricule").value("991101"))
                .andExpect(jsonPath("$.enseignant.prenom").value("Alex"))
                .andExpect(jsonPath("$.entreprise.nom").value("Entreprise Alpha"))
                .andReturn().getResponse();
        long id = json.readTree(creation.getContentAsByteArray()).get("id").asLong();
        String url = API + "/" + id;
        assertThat(creation.getHeader("Location")).isEqualTo(url);
        verifierAffectations(id, 101);

        mvc.perform(get(API).session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[1].id").value(ancien));
        mvc.perform(get(url).session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(7)))
                .andExpect(jsonPath("$.etudiant", aMapWithSize(4)))
                .andExpect(jsonPath("$.enseignant", aMapWithSize(3)))
                .andExpect(jsonPath("$.entreprise", aMapWithSize(2)));

        var modifications = requete(102);
        modifications.put("sujet", "Stage modifié");
        modifications.put("dateFin", "2027-02-01");
        mutation(put(url), admin, modifications).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.sujet").value("Stage modifié"))
                .andExpect(jsonPath("$.dateFin").value("2027-02-01"))
                .andExpect(jsonPath("$.etudiant.id").value(102))
                .andExpect(jsonPath("$.enseignant.id").value(102))
                .andExpect(jsonPath("$.entreprise.id").value(102));
        verifierAffectations(id, 102);
        assertThat(jdbc.queryForObject("select sujet from stages where id = ?", String.class, id))
                .isEqualTo("Stage modifié");

        mutation(delete(url), admin, null).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get(url).session(admin)).andExpect(status().isNotFound());
        assertThat(nombreStages()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sujet", "dateDebut", "dateFin", "etudiantId", "enseignantId", "entrepriseId"})
    void refuseUnChampObligatoireAbsent(String champ) throws Exception {
        var donnees = requete(101);
        donnees.remove(champ);
        mutation(post(API), admin, donnees).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString(champ)));
        assertThat(nombreStages()).isZero();
    }

    @Test
    void refuseFormatsInvalidesDatesInverseesEtSujetsInvalides() throws Exception {
        var donnees = requete(101);
        donnees.put("dateFin", "2027-02-30");
        mutation(post(API), admin, donnees).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Format de requête invalide"));
        mvc.perform(get(API + "/abc").session(admin)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        donnees.put("dateFin", "2027-01-31");
        mutation(post(API), admin, donnees).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("date de fin")));

        donnees.put("dateFin", "2027-05-31");
        for (String sujet : List.of("  ", "a".repeat(256))) {
            donnees.put("sujet", sujet);
            mutation(post(API), admin, donnees).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("sujet")));
        }
        assertThat(nombreStages()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"etudiantId", "enseignantId", "entrepriseId"})
    void refuseUneAffectationIntrouvable(String relation) throws Exception {
        long id = insererStage("Stage existant", "2027-02-01");
        var donnees = requete(102);
        donnees.put(relation, 999);
        mutation(post(API), admin, donnees).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mutation(put(API + "/" + id), admin, donnees).andExpect(status().isNotFound());
        verifierAffectations(id, 101);
        assertThat(nombreStages()).isEqualTo(1);
    }

    @Test
    void refuseLaLectureModificationEtSuppressionDUnStageIntrouvable() throws Exception {
        String url = API + "/999";
        mvc.perform(get(url).session(admin)).andExpect(status().isNotFound());
        mutation(put(url), admin, requete(101)).andExpect(status().isNotFound());
        mutation(delete(url), admin, null).andExpect(status().isNotFound());
    }

    @Test
    void conserveLeCrudSsrDesStages() throws Exception {
        mvc.perform(get("/stages/nouveau").session(admin)).andExpect(status().isOk());
        var csrf = jeton(admin);
        mvc.perform(post("/stages").session(admin).header(csrf.getHeaderName(), csrf.getToken())
                        .param("sujet", "Stage SSR").param("dateDebut", "2027-02-01")
                        .param("dateFin", "2027-05-31").param("etudiantId", "101")
                        .param("enseignantId", "101").param("entrepriseId", "101"))
                .andExpect(redirectedUrl("/stages"));
        long id = jdbc.queryForObject("select id from stages where sujet = 'Stage SSR'", Long.class);
        mvc.perform(get("/stages").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Stage SSR")));
        String url = "/stages/" + id;
        mvc.perform(get(url + "/modifier").session(admin)).andExpect(status().isOk());
        csrf = jeton(admin);
        mvc.perform(post(url + "/modifier").session(admin).header(csrf.getHeaderName(), csrf.getToken())
                        .param("sujet", "Stage SSR modifié").param("dateDebut", "2027-02-01")
                        .param("dateFin", "2027-05-31").param("etudiantId", "102")
                        .param("enseignantId", "102").param("entrepriseId", "102"))
                .andExpect(redirectedUrl("/stages"));
        verifierAffectations(id, 102);
        mutation(post(url + "/supprimer"), admin, null).andExpect(redirectedUrl("/stages"));
        assertThat(nombreStages()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"etapes_stage", "livrables", "observations", "reunions"})
    void protegeChaqueTypeDeSuiviLorsDeLaSuppression(String table) throws Exception {
        long id = insererStage("Stage suivi", "2027-02-01");
        insererSuivi(table, id);
        mutation(delete(API + "/" + id), admin, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(containsString("éléments de suivi")));
        assertThat(nombreStages()).isEqualTo(1);
        assertThat(suivi(table, id)).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"etapes_stage", "livrables", "observations", "reunions"})
    void refuseLaReaffectationPourChaqueTypeDeSuiviEnRestEtSsr(String table) throws Exception {
        long id = insererStage("Stage suivi", "2027-02-01");
        insererSuivi(table, id);
        var historique = suivi(table, id);

        mutation(put(API + "/" + id), admin, requete(102)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(CONFLIT_REAFFECTATION));
        mutation(post("/stages/" + id + "/modifier")
                .param("sujet", "Stage réaffecté").param("dateDebut", "2027-02-01")
                .param("dateFin", "2027-05-31").param("etudiantId", "102")
                .param("enseignantId", "102").param("entrepriseId", "102"), admin, null)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("suivi pédagogique")));

        verifierAffectations(id, 101);
        assertThat(suivi(table, id)).isEqualTo(historique);
        assertThat(jdbc.queryForObject("select sujet from stages where id = ?", String.class, id))
                .isEqualTo("Stage suivi");
    }

    @Test
    void changeLEncadrantSansDeplacerLeSuiviNiModifierLesComptes() throws Exception {
        long id = insererStage("Stage à réaffecter", "2027-02-01");
        for (String table : TABLES_SUIVI) {
            insererSuivi(table, id);
        }
        var historique = TABLES_SUIVI.stream().map(table -> suivi(table, id)).toList();
        var comptes = jdbc.queryForList("select * from utilisateurs order by id");
        String etudiant = "/mon-stage/" + id;
        String enseignant = "/stages/" + id + "/etapes";
        var ancienEtudiant = session("etudiant-alpha", "ETUDIANT");
        var ancienEnseignant = session("enseignant-alpha", "ENSEIGNANT");
        var nouvelEtudiant = session("etudiant-beta", "ETUDIANT");
        var nouvelEnseignant = session("enseignant-beta", "ENSEIGNANT");

        mvc.perform(get(etudiant).session(ancienEtudiant)).andExpect(status().isOk());
        mvc.perform(get(enseignant).session(ancienEnseignant)).andExpect(status().isOk());
        mvc.perform(get(etudiant).session(nouvelEtudiant)).andExpect(status().isForbidden());
        mvc.perform(get(enseignant).session(nouvelEnseignant)).andExpect(status().isForbidden());

        var modifications = requete(102);
        modifications.put("etudiantId", 101);
        modifications.put("dateFin", "2027-06-30");
        mutation(put(API + "/" + id), admin, modifications).andExpect(status().isOk())
                .andExpect(jsonPath("$.etudiant.id").value(101))
                .andExpect(jsonPath("$.enseignant.id").value(102))
                .andExpect(jsonPath("$.entreprise.id").value(102))
                .andExpect(jsonPath("$.dateFin").value("2027-06-30"));
        mvc.perform(get(etudiant).session(ancienEtudiant)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Livrable fictif")));
        mvc.perform(get(enseignant).session(ancienEnseignant)).andExpect(status().isForbidden());
        long etapeId = jdbc.queryForObject("select id from etapes_stage where stage_id = ?", Long.class, id);
        mutation(post(etudiant + "/etapes/" + etapeId + "/declarer")
                .param("commentaire", "Étudiant non affecté"), nouvelEtudiant, null)
                .andExpect(status().isForbidden());
        mutation(post(enseignant + "/" + etapeId + "/valider"), ancienEnseignant, null)
                .andExpect(status().isForbidden());
        mvc.perform(get(etudiant).session(nouvelEtudiant)).andExpect(status().isForbidden());
        mvc.perform(get(enseignant).session(nouvelEnseignant)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Étape fictive")));
        mvc.perform(get("/mes-stages").session(ancienEnseignant)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Stage de test"))));
        mvc.perform(get("/mes-stages").session(nouvelEnseignant)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Stage de test")));
        assertThat(TABLES_SUIVI.stream().map(table -> suivi(table, id)).toList()).isEqualTo(historique);
        assertThat(jdbc.queryForList("select * from utilisateurs order by id")).isEqualTo(comptes);
    }

    @Test
    void afficheLesMemesHuitCompteursQueLeDashboardSsr() throws Exception {
        long id = insererStage("Stage avec suivi", "2027-02-01");
        for (String table : TABLES_SUIVI) {
            insererSuivi(table, id);
        }
        insererSuivi("etapes_stage", id);
        var attendus = Map.of("etudiants", 2L, "enseignants", 2L, "entreprises", 2L, "stages", 1L,
                "reunions", 1L, "observations", 1L, "etapes", 2L, "livrables", 1L);
        mvc.perform(get("/dashboard").session(admin)).andExpect(status().isOk())
                .andExpect(model().attribute("stats", attendus));
        var resultat = mvc.perform(get(STATS).session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(8)));
        for (var entree : attendus.entrySet()) {
            resultat.andExpect(jsonPath("$." + entree.getKey()).value(entree.getValue().intValue()));
        }
    }

    @Test
    void exigeUneSessionSurLesDeuxRessourcesEtConserveLaRedirectionSsr() throws Exception {
        for (String url : List.of(API, API + "/999", STATS)) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value(401));
        }
        mvc.perform(get("/stages")).andExpect(redirectedUrl("/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ENSEIGNANT", "ETUDIANT"})
    void refuseLaLectureEtLesMutationsAuxAutresRoles(String role) throws Exception {
        var autre = session("compte-test", role);
        for (String url : List.of(API, API + "/999", STATS)) {
            mvc.perform(get(url).session(autre)).andExpect(status().isForbidden());
        }
        mutation(post(API), autre, requete(101)).andExpect(status().isForbidden());
        mutation(put(API + "/999"), autre, requete(101)).andExpect(status().isForbidden());
        mutation(delete(API + "/999"), autre, null).andExpect(status().isForbidden());
    }

    @Test
    void rejetteLesMutationsSansCsrfOuAvecLeJetonDUneAutreSession() throws Exception {
        var jetonExterne = jeton(session("autre-admin-test", "ADMIN"));
        String url = API + "/" + insererStage("Stage existant", "2027-02-01");
        for (var requete : List.of(post(API), put(url), delete(url))) {
            requete.session(admin).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(requete(101)));
            mvc.perform(requete).andExpect(status().isForbidden());
            mvc.perform(requete.header(jetonExterne.getHeaderName(), jetonExterne.getToken()))
                    .andExpect(status().isForbidden());
        }
        assertThat(nombreStages()).isEqualTo(1);
    }

    @Test
    void invalideLaSessionApresDeconnexion() throws Exception {
        mvc.perform(get(STATS).session(admin)).andExpect(status().isOk());
        mutation(post("/logout"), admin, null).andExpect(redirectedUrl("/login?logout"));
        assertThat(admin.isInvalid()).isTrue();
        mvc.perform(get(STATS)).andExpect(status().isUnauthorized());
        mvc.perform(get(API)).andExpect(status().isUnauthorized());
    }

    @Test
    void unPutConcurrentDuneSuppressionNeRecreePasLeStage() throws Exception {
        long id = insererStage("Stage supprimé", "2027-02-01");
        pendantTransaction(
                () -> jdbc.update("delete from stages where id = ?", id),
                () -> mutation(put(API + "/" + id), admin, requete(102)))
                .andExpect(status().isNotFound());
        assertThat(nombreStages()).isZero();
    }

    @Test
    void uneReferenceSupprimeePendantLaCreationDonneUnConflit() throws Exception {
        pendantTransaction(
                () -> jdbc.update("delete from entreprises where id = 102"),
                () -> mutation(post(API), admin, requete(102)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("affectation")));
        assertThat(nombreStages()).isZero();
    }

    @Test
    void unSuiviAjoutePendantLaSuppressionResteEnBase() throws Exception {
        long id = insererStage("Stage suivi", "2027-02-01");
        pendantTransaction(
                () -> insererSuivi("observations", id),
                () -> mutation(delete(API + "/" + id), admin, null))
                .andExpect(status().isConflict());
        assertThat(nombreStages()).isEqualTo(1);
        assertThat(suivi("observations", id)).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void conserveLEtudiantReferenceEtAfficheLeConflitEnRestEtSsr(boolean avecCompte) throws Exception {
        String message;
        if (avecCompte) {
            message = "Confirmez la suppression de la fiche et du compte.";
        } else {
            jdbc.update("delete from utilisateurs where etudiant_id = 101");
            insererStage("Stage de l'étudiant", "2027-02-01");
            message = "Impossible de supprimer un étudiant ayant des stages";
        }
        var etudiant = jdbc.queryForMap("select * from etudiants where id = 101");
        var stages = jdbc.queryForList("select * from stages where etudiant_id = 101");
        var comptes = jdbc.queryForList("select * from utilisateurs where etudiant_id = 101");

        mutation(delete("/api/etudiants/101"), admin, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(message));
        var retour = mutation(post("/etudiants/101/supprimer"), admin, null)
                .andExpect(redirectedUrl("/etudiants")).andReturn();
        assertThat(retour.getFlashMap().get("erreur")).isEqualTo(message);
        assertThat(jdbc.queryForMap("select * from etudiants where id = 101")).isEqualTo(etudiant);
        assertThat(jdbc.queryForList("select * from stages where etudiant_id = 101")).isEqualTo(stages);
        assertThat(jdbc.queryForList("select * from utilisateurs where etudiant_id = 101")).isEqualTo(comptes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nom", "prenom", "email", "filiere"})
    void appliqueLaMemeLimiteDeLongueurEnRestEtSsr(String champ) throws Exception {
        var donnees = new HashMap<String, Object>(Map.of("matricule", "001234", "nom", "Fictif",
                "prenom", "Camille", "email", "camille-long@example.test", "filiere", "Informatique"));
        String limite = champ.equals("email")
                ? "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(62)
                : "a".repeat(255);
        if (!champ.equals("email")) donnees.put(champ, limite);
        String secret = java.util.UUID.randomUUID().toString();
        donnees.put("motDePasse", secret);
        donnees.put("confirmationMotDePasse", secret);
        mutation(post("/api/etudiants"), admin, donnees).andExpect(status().isCreated())
                .andExpect(jsonPath("$." + champ).value(donnees.get(champ)))
                .andExpect(jsonPath("$.matricule").value("001234"));
        long id = jdbc.queryForObject("select id from etudiants where matricule = '001234'", Long.class);
        String rest = "/api/etudiants/" + id;
        String ssr = "/etudiants/" + id + "/modifier";
        donnees.remove("motDePasse");
        donnees.remove("confirmationMotDePasse");
        if (champ.equals("email")) {
            // L'adresse de fiche peut atteindre 255 caractères si le login est indépendant.
            mutation(post(rest + "/compte"), admin, Map.of("action", "identifiant", "email", "login@example.test"))
                    .andExpect(status().isNoContent());
            donnees.put(champ, limite);
        }
        mutation(put(rest), admin, donnees).andExpect(status().isOk());
        mutation(formulaireEtudiant(ssr, donnees), admin, null).andExpect(redirectedUrl("/etudiants"));

        donnees.put(champ, limite + "e");
        for (var requete : List.of(post("/api/etudiants"), put(rest))) {
            mutation(requete, admin, donnees).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString(champ + " : ")))
                    .andExpect(jsonPath("$.message").value(containsString("255 caractères")));
        }
        for (String url : List.of("/etudiants", ssr)) {
            mutation(formulaireEtudiant(url, donnees), admin, null).andExpect(status().isOk())
                    .andExpect(content().string(containsString("255 caractères")));
        }
        assertThat(jdbc.queryForMap("select * from etudiants where id = ?", id)).containsEntry(champ, limite);
    }

    private MockHttpServletRequestBuilder formulaireEtudiant(String url, Map<String, Object> donnees) {
        var formulaire = post(url);
        donnees.forEach((champ, valeur) -> formulaire.param(champ, valeur.toString()));
        return formulaire;
    }

    @Test
    void refuseLaSuppressionQuandUnCompteEstRattacheEntreTemps() throws Exception {
        jdbc.update("delete from utilisateurs where etudiant_id = 102");
        pendantTransaction(() -> jdbc.update("""
                insert into utilisateurs (username, password_hash, actif, role, etudiant_id)
                values ('etudiant-concurrent', 'fixture', true, 'ETUDIANT', 102)
                """), () -> mutation(delete("/api/etudiants/102"), admin, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Impossible de supprimer un étudiant encore référencé"));
        assertThat(jdbc.queryForObject("select etudiant_id from utilisateurs where username = 'etudiant-concurrent'",
                Long.class)).isEqualTo(102L);
        assertThat(jdbc.queryForObject("select count(*) from etudiants where id = 102", Long.class)).isEqualTo(1);
    }

    @Test
    void uneSuppressionConcurrenteDuMemeEtudiantDonne404() throws Exception {
        jdbc.update("delete from utilisateurs where etudiant_id = 102");
        pendantTransaction(() -> jdbc.update("delete from etudiants where id = 102"),
                () -> mutation(delete("/api/etudiants/102"), admin, null)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from etudiants where id = 102", Long.class)).isZero();
    }

    private ResultActions pendantTransaction(Runnable modification, Callable<ResultActions> appel) throws Exception {
        var executant = Executors.newSingleThreadExecutor();
        try {
            var resultat = new TransactionTemplate(transactions).execute(ignored -> {
                modification.run();
                var requete = executant.submit(appel);
                long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                boolean attendLeVerrou = false;
                while (!requete.isDone() && System.nanoTime() < limite) {
                    jdbc.execute("select pg_stat_clear_snapshot()");
                    attendLeVerrou = Boolean.TRUE.equals(jdbc.queryForObject("""
                        select exists (select 1 from pg_stat_activity
                        where datname = current_database() and pg_backend_pid() = any(pg_blocking_pids(pid)))
                        """, Boolean.class));
                    if (attendLeVerrou) {
                        break;
                    }
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(25));
                }
                assertThat(attendLeVerrou).as("la requête HTTP attend le verrou PostgreSQL").isTrue();
                return requete;
            });
            return resultat.get(10, TimeUnit.SECONDS);
        } finally {
            executant.shutdownNow();
        }
    }

    private Map<String, Object> requete(int affectation) {
        return new HashMap<>(Map.of("sujet", "Stage de test", "dateDebut", "2027-02-01",
                "dateFin", "2027-05-31", "etudiantId", affectation,
                "enseignantId", affectation, "entrepriseId", affectation));
    }

    private long insererStage(String sujet, String dateDebut) {
        return jdbc.queryForObject("""
            insert into stages (sujet, date_debut, date_fin, etudiant_id, enseignant_id, entreprise_id)
            values (?, cast(? as date), date '2027-05-31', 101, 101, 101) returning id
            """, Long.class, sujet, dateDebut);
    }

    private void insererSuivi(String table, long id) {
        String requete = switch (table) {
            case "etapes_stage" -> """
                insert into etapes_stage (titre, ordre, statut, stage_id) values ('Étape fictive', 1, 'A_FAIRE', ?)
                """;
            case "livrables" -> """
                insert into livrables (titre, description, date_depot, stage_id)
                values ('Livrable fictif', 'Description', timestamp '2027-04-05 09:00:00', ?)
                """;
            case "observations" -> """
                insert into observations (contenu, date_observation, stage_id)
                values ('Observation fictive', timestamp '2027-04-05 09:00:00', ?)
                """;
            case "reunions" -> """
                insert into reunions (sujet, date_reunion, stage_id)
                values ('Réunion fictive', timestamp '2027-04-05 09:00:00', ?)
                """;
            default -> throw new IllegalArgumentException(table);
        };
        jdbc.update(requete, id);
    }

    private List<Map<String, Object>> suivi(String table, long id) {
        return jdbc.queryForList("select * from " + table + " where stage_id = ? order by id", id);
    }

    private void verifierAffectations(long id, long affectation) {
        var liens = jdbc.queryForMap("select etudiant_id, enseignant_id, entreprise_id from stages where id = ?", id);
        assertThat(liens).containsExactlyInAnyOrderEntriesOf(Map.of(
                "etudiant_id", affectation, "enseignant_id", affectation, "entreprise_id", affectation));
    }

    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test
    void conflitConcurrentDeLoginAnnuleLaFiche() throws Exception {
        String secret = java.util.UUID.randomUUID().toString();
        pendantTransaction(() -> jdbc.update("""
                insert into utilisateurs(username,password_hash,actif,role)
                values ('reserve@example.com','fixture',true,'ADMIN')
                """), () -> mutation(post("/api/enseignants"), admin, Map.of("email", "reserve@example.com",
                        "prenom", "Test", "nom", "Test", "motDePasse", secret, "confirmationMotDePasse", secret)))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from enseignants where email='reserve@example.com'",
                Long.class)).isZero();
    }

    @Test
    void interditLaGestionDunAdminMemeSiUneAncienneLiaisonEstIncoherente() throws Exception {
        jdbc.update("update utilisateurs set role='ADMIN' where enseignant_id=101");
        String url = "/api/enseignants/101";
        mutation(post(url + "/compte"), admin, Map.of("action", "desactiver")).andExpect(status().isConflict());
        mutation(delete(url).param("confirmer", "true"), admin, null).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select actif from utilisateurs where enseignant_id=101", Boolean.class)).isTrue();
    }

    @Test
    void erreurSsrConserveLaFicheSaisieSansRenvoyerLesSecrets() throws Exception {
        String secret = java.util.UUID.randomUUID().toString();
        var retour = mutation(post("/enseignants").param("nom", "Exemple").param("prenom", "Test")
                .param("email", "ssr@example.com").param("motDePasse", secret)
                .param("confirmationMotDePasse", secret + "x"), admin, null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(retour.contains(secret)).isFalse();
        assertThat(retour).contains("ssr@example.com", "Les mots de passe ne correspondent pas.");
    }

    @Test
    void cycleCompteEtudiant() throws Exception {
        String secret = " " + java.util.UUID.randomUUID() + " ";
        String nouveau = java.util.UUID.randomUUID().toString();
        String email = "ahmed.trabelsi@example.com";
        var data = new HashMap<String, Object>(Map.of("nom", "Trabelsi", "prenom", "Ahmed",
                "email", " AHMED.Trabelsi@example.com ", "matricule", "000010", "filiere", "GLID",
                "motDePasse", secret, "confirmationMotDePasse", secret, "role", "ADMIN"));
        String url = "/api/etudiants";
        mvc.perform(post(url).session(admin)).andExpect(status().isForbidden());
        mutation(post(url), session("enseignant-alpha", "ENSEIGNANT"), data).andExpect(status().isForbidden());
        var creation = mutation(post(url), admin, data).andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email)).andExpect(jsonPath("$.compteActif").value(true))
                .andReturn().getResponse();
        assertThat(creation.getContentAsString().contains(secret)).isFalse();
        assertThat(creation.getContentAsString()).doesNotContain("motDePasse", "confirmationMotDePasse", "password");
        String fiche = creation.getHeader("Location");
        String compte = fiche + "/compte";
        String sql = "select password_hash from utilisateurs where username=? and role='ETUDIANT' and enseignant_id is null";
        String hash = jdbc.queryForObject(sql, String.class, email);
        assertThat(encoder.matches(secret, hash)).isTrue();
        var eleve = connecter(email, secret);
        mutation(post(compte), eleve, Map.of("action", "desactiver")).andExpect(status().isForbidden());
        mutation(post(compte), admin, Map.of("action", "creer")).andExpect(status().isConflict());
        mutation(post(url), admin, data).andExpect(status().isConflict());
        data.put("matricule", "000011");
        data.put("email", "invalide");
        mutation(post(url), admin, data).andExpect(status().isBadRequest());
        data.put("email", "nouveau@example.com");
        data.remove("motDePasse");
        data.remove("confirmationMotDePasse");
        mutation(put(fiche), admin, data).andExpect(status().isOk());
        assertThat(hash.equals(jdbc.queryForObject(sql, String.class, data.get("email")))).isTrue();
        mvc.perform(get("/api/me").session(eleve)).andExpect(status().isUnauthorized());
        var session = connecter("nouveau@example.com", secret);
        mutation(post(compte), admin, Map.of("action", "reinitialiser", "motDePasse", nouveau,
                "confirmationMotDePasse", nouveau)).andExpect(status().isNoContent());
        mvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        mutation(post("/login").param("username", "nouveau@example.com").param("password", secret),
                new MockHttpSession(), null).andExpect(redirectedUrl("/login?error"));
        connecter("nouveau@example.com", nouveau);
        mutation(delete(fiche).param("confirmer", "true"), admin, null).andExpect(status().isNoContent());
        mvc.perform(get(fiche).session(admin)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from utilisateurs where username='nouveau@example.com'", Long.class)).isZero();
    }

    private MockHttpSession connecter(String login, String secret) throws Exception {
        return (MockHttpSession) mutation(post("/login").param("username", login).param("password", secret),
                new MockHttpSession(), null).andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession();
    }

    @Test
    void compteEnseignantEtRollback() throws Exception {
        String secret = java.util.UUID.randomUUID().toString();
        String login = "sami.benali@example.com";
        var data = new HashMap<String, Object>(Map.of("nom", "Ben Ali", "prenom", "Sami",
                "email", login, "specialite", "Génie logiciel", "motDePasse", secret, "confirmationMotDePasse", secret));
        String url = "/api/enseignants";
        mutation(post(url), admin, data).andExpect(status().isCreated());
        var session = connecter(login.toUpperCase(java.util.Locale.ROOT), secret);
        mvc.perform(get("/api/me").session(session)).andExpect(jsonPath("$.role").value("ENSEIGNANT"));
        var id = jdbc.queryForObject("select enseignant_id from utilisateurs where username=?", Long.class, login);
        assertThat(jdbc.queryForObject("select id from utilisateurs where username=?", Long.class, login)).isNotEqualTo(id);
        long stage = insererStage("Réaffectation", "2027-02-01");
        String portail = "/api/enseignant/stages/" + stage;
        mvc.perform(get(portail).session(session)).andExpect(status().isForbidden());
        var affectation = requete(101);
        affectation.put("enseignantId", id);
        mutation(put(API + "/" + stage), admin, affectation).andExpect(status().isOk());
        mvc.perform(get(portail).session(session)).andExpect(status().isOk());
        mutation(delete(url + "/" + id).param("confirmer", "true"), admin, null).andExpect(status().isConflict());
        mutation(put(API + "/" + stage), admin, requete(101)).andExpect(status().isOk());
        mvc.perform(get(portail).session(session)).andExpect(status().isForbidden());
        mutation(delete(url + "/" + id).param("confirmer", "true"), admin, null).andExpect(status().isNoContent());
        mvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        mutation(post(url), admin, data).andExpect(status().isCreated());
        var autre = Map.<String, Object>of("nom", "Test", "prenom", "Test", "matricule", "000012",
                "email", login, "motDePasse", secret, "confirmationMotDePasse", secret);
        mutation(post("/api/etudiants"), admin, autre).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from etudiants where matricule='000012'", Long.class)).isZero();
        data.put("email", "incomplet@example.com");
        data.remove("confirmationMotDePasse");
        mutation(post(url), admin, data).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from enseignants where email='incomplet@example.com'", Long.class)).isZero();
    }

    @Test
    void rattacheUneFicheSansPerdreSonStage() throws Exception {
        jdbc.update("delete from utilisateurs where etudiant_id=101");
        long stage = insererStage("Stage conservé", "2027-02-01");
        String secret = java.util.UUID.randomUUID().toString();
        String url = "/api/etudiants/101";
        mutation(post(url + "/compte"), admin, Map.of("action", "creer", "email", "test@example.com",
                "motDePasse", secret, "confirmationMotDePasse", secret)).andExpect(status().isCreated());
        var session = connecter("test@example.com", secret);
        mutation(put(url), admin, Map.of("nom", "Fictif", "prenom", "Camille", "email", "autre@example.test",
                "matricule", "991101")).andExpect(status().isOk());
        mutation(delete(url).param("confirmer", "true"), admin, null).andExpect(status().isConflict());
        mvc.perform(get("/api/etudiant/stages/" + stage).session(session)).andExpect(status().isOk());
        mutation(post(url + "/compte"), admin, Map.of("action", "desactiver")).andExpect(status().isNoContent());
        mvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        mutation(post(url + "/compte"), admin, Map.of("action", "activer")).andExpect(status().isNoContent());
        connecter("test@example.com", secret);
    }

    private long nombreStages() {
        return jdbc.queryForObject("select count(*) from stages", Long.class);
    }

    private MockHttpSession session(String username, String role) {
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new UsernamePasswordAuthenticationToken(username, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexte);
        return session;
    }

    private CsrfToken jeton(MockHttpSession session) throws Exception {
        var requete = mvc.perform(get("/login").session(session)).andReturn().getRequest();
        return (CsrfToken) requete.getAttribute(CsrfToken.class.getName());
    }

    private ResultActions mutation(MockHttpServletRequestBuilder requete, MockHttpSession session,
            Map<String, Object> donnees) throws Exception {
        var csrf = jeton(session);
        requete.session(session).header(csrf.getHeaderName(), csrf.getToken());
        if (donnees != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(donnees));
        }
        return mvc.perform(requete);
    }
}
