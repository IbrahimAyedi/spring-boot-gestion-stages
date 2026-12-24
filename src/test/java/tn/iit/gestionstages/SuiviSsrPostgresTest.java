package tn.iit.gestionstages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tn.iit.gestionstages.config.PostgresTestConfiguration;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.open-in-view=false",
    "spring.sql.init.mode=never"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SuiviSsrPostgresTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;

    private long stage;
    private long autreStage;
    private long etape;
    private long autreEtape;

    @BeforeEach
    void preparerStages() {
        jdbc.update("insert into entreprises (id, nom) values (101, 'Entreprise fictive')");
        jdbc.update("""
            insert into etudiants (id, matricule, prenom, nom, email) values
                (101, '123456', 'Camille', 'Test', 'camille@example.test'),
                (102, '123457', 'Dominique', 'Test', 'dominique@example.test')
            """);
        jdbc.update("""
            insert into enseignants (id, prenom, nom, email) values
                (101, 'Alex', 'Test', 'alex@example.test'),
                (102, 'Sacha', 'Test', 'sacha@example.test')
            """);
        jdbc.update("""
            insert into utilisateurs (username, password_hash, actif, role, etudiant_id, enseignant_id) values
                ('etudiant-suivi', 'fixture', true, 'ETUDIANT', 101, null),
                ('autre-etudiant-suivi', 'fixture', true, 'ETUDIANT', 102, null),
                ('enseignant-suivi', 'fixture', true, 'ENSEIGNANT', null, 101),
                ('autre-enseignant-suivi', 'fixture', true, 'ENSEIGNANT', null, 102)
            """);
        stage = creerStage("Stage pilote", 101);
        autreStage = creerStage("Autre stage", 102);
        etape = creerEtape(stage, "A_FAIRE");
        autreEtape = creerEtape(autreStage, "EN_COURS");
    }

    @AfterEach
    void retirerFixtures() {
        jdbc.update("delete from observations where stage_id in (?, ?)", stage, autreStage);
        jdbc.update("delete from reunions where stage_id in (?, ?)", stage, autreStage);
        jdbc.update("delete from etapes_stage where stage_id in (?, ?)", stage, autreStage);
        jdbc.update("delete from stages where id in (?, ?)", stage, autreStage);
        jdbc.update("delete from utilisateurs where etudiant_id in (101,102) or enseignant_id in (101,102)");
        jdbc.update("delete from etudiants where id in (101,102)");
        jdbc.update("delete from enseignants where id in (101,102)");
        jdbc.update("delete from entreprises where id = 101");
    }

    @Test
    void lesTroisFormulairesSignalentLesDepassementsSansErreurServeur() throws Exception {
        var admin = session("admin", "ADMIN");
        String tropLong = "x".repeat(256);
        for (var requete : List.of(
                avecCsrf("/stages", admin).param("sujet", tropLong)
                        .param("dateDebut", "2027-01-01").param("dateFin", "2027-02-01")
                        .param("etudiantId", "101").param("enseignantId", "101").param("entrepriseId", "101"),
                avecCsrf("/enseignants", admin).param("nom", tropLong).param("prenom", "Test")
                        .param("email", "limite@example.test"),
                avecCsrf("/entreprises", admin).param("nom", tropLong))) {
            mvc.perform(requete).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Maximum 255 caractères")))
                    .andExpect(content().string(containsString("maxlength=\"255\"")));
        }
    }

    @Test
    void administrationNePeutNiValiderNiEffacerLeSuivi() throws Exception {
        var admin = session("admin", "ADMIN");
        String url = "/stages/" + stage + "/etapes";
        mvc.perform(avecCsrf(url, admin).param("titre", "Nouvelle").param("ordre", "9")
                        .param("statut", "VALIDEE").param("dateValidation", "2026-01-01")
                        .param("commentaireAvancement", "Interdit"))
                .andExpect(redirectedUrl(url));
        long id = jdbc.queryForObject("select id from etapes_stage where stage_id = ? and ordre = 9",
                Long.class, stage);
        assertThat(valeurEtape(id, "statut")).isEqualTo("A_FAIRE");
        assertThat(valeurEtape(id, "date_validation")).isNull();
        assertThat(valeurEtape(id, "commentaire_avancement")).isNull();

        String modifier = url + "/" + id + "/modifier";
        for (String statut : List.of("A_FAIRE", "EN_COURS", "VALIDEE")) {
            if (statut.equals("EN_COURS")) {
                mvc.perform(avecCsrf(declaration(stage, id), session("etudiant-suivi", "ETUDIANT"))
                        .param("commentaire", "Travail remis")).andExpect(flash().attributeExists("succes"));
            } else if (statut.equals("VALIDEE")) {
                mvc.perform(avecCsrf(url + "/" + id + "/valider", session("enseignant-suivi", "ENSEIGNANT")))
                        .andExpect(flash().attributeExists("succes"));
            }
            String date = valeurEtape(id, "date_validation");
            mvc.perform(get(modifier).session(admin)).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("name=\"statut\""))));
            mvc.perform(avecCsrf(modifier, admin).param("titre", "Titre " + statut).param("ordre", "9")
                            .param("statut", statut.equals("A_FAIRE") ? "VALIDEE" : "A_FAIRE")
                            .param("commentaireAvancement", "Interdit").param("dateValidation", "2000-01-01"))
                    .andExpect(redirectedUrl(url));
            assertThat(valeurEtape(id, "titre")).isEqualTo("Titre " + statut);
            assertThat(valeurEtape(id, "statut")).isEqualTo(statut);
            assertThat(valeurEtape(id, "date_validation")).isEqualTo(date);
            assertThat(valeurEtape(id, "commentaire_avancement"))
                    .isEqualTo(statut.equals("A_FAIRE") ? null : "Travail remis");
        }
    }

    @Test
    void declarationModifiablePuisValidationPersistee() throws Exception {
        MockHttpSession etudiant = session("etudiant-suivi", "ETUDIANT");
        MockHttpSession enseignant = session("enseignant-suivi", "ENSEIGNANT");
        String suivi = "/stages/" + stage + "/etapes";
        String valider = suivi + "/" + etape + "/valider";
        String declarer = declaration(stage, etape);

        mvc.perform(avecCsrf(declarer, etudiant).param("commentaire", "  Premiers résultats  ")
                        .param("statut", "VALIDEE").param("dateValidation", "2000-01-01"))
                .andExpect(redirectedUrl("/mon-stage/" + stage + "#progression"))
                .andExpect(flash().attribute("succes", "Avancement déclaré."));
        assertThat(valeurEtape(etape, "statut")).isEqualTo("EN_COURS");
        assertThat(valeurEtape(etape, "commentaire_avancement")).isEqualTo("Premiers résultats");
        assertThat(valeurEtape(etape, "date_validation")).isNull();

        mvc.perform(avecCsrf(declarer, etudiant).param("commentaire", "Prototype prêt"))
                .andExpect(flash().attributeExists("succes"));
        mvc.perform(get(suivi).session(enseignant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Prototype prêt")))
                .andExpect(content().string(containsString(valider)))
                .andExpect(content().string(not(containsString("Ajouter une étape"))));

        mvc.perform(avecCsrf(valider, enseignant).param("dateValidation", "2000-01-01"))
                .andExpect(redirectedUrl(suivi))
                .andExpect(flash().attribute("succes", "Étape validée."));
        assertThat(valeurEtape(etape, "statut")).isEqualTo("VALIDEE");
        assertThat(valeurEtape(etape, "date_validation")).isEqualTo(LocalDate.now().toString());

        mvc.perform(avecCsrf(declarer, etudiant).param("commentaire", "Modification interdite"))
                .andExpect(flash().attribute("erreur", "Cette étape est déjà validée."));
        mvc.perform(avecCsrf(valider, enseignant)).andExpect(flash().attributeExists("erreur"));
        assertThat(valeurEtape(etape, "commentaire_avancement")).isEqualTo("Prototype prêt");
        mvc.perform(get("/mon-stage/" + stage).session(etudiant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Validée")))
                .andExpect(content().string(containsString("Prototype prêt")))
                .andExpect(content().string(not(containsString(declarer))));
    }

    @Test
    void declarationVerifieProprieteCsrfEtCommentaire() throws Exception {
        MockHttpSession etudiant = session("etudiant-suivi", "ETUDIANT");
        String declarer = declaration(stage, etape);
        mvc.perform(post(declarer).session(etudiant).param("commentaire", "Sans jeton"))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(declaration(autreStage, autreEtape), etudiant).param("commentaire", "Autre stage"))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(declaration(stage, autreEtape), etudiant).param("commentaire", "Autre étape"))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(declarer, etudiant).param("commentaire", " "))
                .andExpect(flash().attributeExists("erreur"));
        mvc.perform(avecCsrf(declarer, etudiant).param("commentaire", "x".repeat(2001)))
                .andExpect(flash().attributeExists("erreur"));
        assertThat(valeurEtape(etape, "statut")).isEqualTo("A_FAIRE");
        assertThat(valeurEtape(autreEtape, "commentaire_avancement")).isNull();
    }

    @Test
    void validationExigeEnseignantAffecteDeclarationEtCsrf() throws Exception {
        MockHttpSession enseignant = session("enseignant-suivi", "ENSEIGNANT");
        String suivi = "/stages/" + stage + "/etapes";
        String valider = suivi + "/" + etape + "/valider";
        mvc.perform(post(valider).session(enseignant)).andExpect(status().isForbidden());
        mvc.perform(get(valider).session(enseignant)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(valider, session("etudiant-suivi", "ETUDIANT"))).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(valider, session("autre-enseignant-suivi", "ENSEIGNANT")))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(suivi + "/" + autreEtape + "/valider", enseignant))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf(valider, enseignant)).andExpect(flash().attributeExists("erreur"));

        String ancienSuivi = "/stages/" + autreStage + "/etapes";
        mvc.perform(avecCsrf(ancienSuivi + "/" + autreEtape + "/valider",
                        session("autre-enseignant-suivi", "ENSEIGNANT")))
                .andExpect(flash().attributeExists("erreur"));
        assertThat(valeurEtape(etape, "date_validation")).isNull();
        assertThat(valeurEtape(autreEtape, "statut")).isEqualTo("EN_COURS");
    }

    @Test
    void enseignantEtEtudiantVoientLesRelationsEtObservationsDeLeurStage() throws Exception {
        MockHttpSession enseignant = session("enseignant-suivi", "ENSEIGNANT");
        MockHttpSession etudiant = session("etudiant-suivi", "ETUDIANT");
        String observations = "/stages/" + stage + "/observations";

        mvc.perform(get("/mes-stages").session(enseignant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Camille Test")))
                .andExpect(content().string(containsString("123456")))
                .andExpect(content().string(containsString("Entreprise fictive")))
                .andExpect(content().string(not(containsString("Autre stage"))));
        mvc.perform(get("/stages/" + autreStage + "/etapes").session(enseignant))
                .andExpect(status().isForbidden());
        mvc.perform(get("/mon-stage/" + autreStage).session(etudiant)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(observations, enseignant).param("dateObservation", "2026-12-10T11:00")
                        .param("contenu", "Essais concluants").param("recommandation", "Documenter les essais"))
                .andExpect(redirectedUrl(observations));
        mvc.perform(get("/mon-stage/" + stage).session(etudiant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alex Test")))
                .andExpect(content().string(containsString("Entreprise fictive")))
                .andExpect(content().string(containsString("10/12/2026 11:00")))
                .andExpect(content().string(containsString("Essais concluants")))
                .andExpect(content().string(containsString("Documenter les essais")))
                .andExpect(content().string(not(containsString("action=\"" + observations))));
        mvc.perform(get("/mon-stage/" + stage).session(session("autre-etudiant-suivi", "ETUDIANT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void reunionsModifiablesUniquementDansLeStageAffecte() throws Exception {
        MockHttpSession enseignant = session("enseignant-suivi", "ENSEIGNANT");
        String reunions = "/stages/" + stage + "/reunions";
        mvc.perform(formulaireReunion(reunions, enseignant, "Réunion fictive")).andExpect(redirectedUrl(reunions));
        Long reunion = jdbc.queryForObject("select id from reunions where stage_id = ?", Long.class, stage);
        String modifier = reunions + "/" + reunion + "/modifier";
        String supprimer = reunions + "/" + reunion + "/supprimer";

        mvc.perform(get(modifier).session(enseignant)).andExpect(status().isOk());
        mvc.perform(formulaireReunion(modifier, enseignant, " ")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Le sujet est obligatoire")));
        mvc.perform(formulaireReunion(modifier, session("autre-enseignant-suivi", "ENSEIGNANT"), "Interdit"))
                .andExpect(status().isForbidden());
        mvc.perform(avecCsrf("/stages/" + autreStage + "/reunions/" + reunion + "/supprimer",
                        session("autre-enseignant-suivi", "ENSEIGNANT")))
                .andExpect(status().isForbidden());
        mvc.perform(formulaireReunion(modifier, enseignant, "Réunion modifiée"))
                .andExpect(redirectedUrl(reunions));
        assertThat(jdbc.queryForObject("select sujet from reunions where id = ?", String.class, reunion))
                .isEqualTo("Réunion modifiée");
        mvc.perform(post(supprimer).session(enseignant)).andExpect(status().isForbidden());
        mvc.perform(avecCsrf(supprimer, enseignant)).andExpect(redirectedUrl(reunions));
        assertThat(jdbc.queryForObject("select count(*) from reunions where id = ?", Long.class, reunion)).isZero();
    }

    private long creerStage(String sujet, int personne) {
        return jdbc.queryForObject("""
            insert into stages (sujet, date_debut, date_fin, etudiant_id, enseignant_id, entreprise_id)
            values (?, date '2026-12-01', date '2027-03-31', ?, ?, 101) returning id
            """, Long.class, sujet, personne, personne);
    }

    private long creerEtape(long idStage, String statut) {
        return jdbc.queryForObject("""
            insert into etapes_stage (titre, ordre, statut, stage_id)
            values ('Prototype', 1, ?, ?) returning id
            """, Long.class, statut, idStage);
    }

    private String valeurEtape(long idEtape, String colonne) {
        return jdbc.queryForObject("select " + colonne + "::text from etapes_stage where id = ?", String.class, idEtape);
    }

    private String declaration(long idStage, long idEtape) {
        return "/mon-stage/" + idStage + "/etapes/" + idEtape + "/declarer";
    }

    private MockHttpServletRequestBuilder formulaireReunion(String url, MockHttpSession session, String sujet)
            throws Exception {
        return avecCsrf(url, session).param("sujet", sujet).param("dateReunion", "2026-12-10T12:00")
                .param("compteRendu", "Point de suivi");
    }

    private MockHttpSession session(String username, String role) {
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new UsernamePasswordAuthenticationToken(username, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexte);
        return session;
    }

    private MockHttpServletRequestBuilder avecCsrf(String url, MockHttpSession session) throws Exception {
        var requete = mvc.perform(get("/login").session(session)).andReturn().getRequest();
        var csrf = (CsrfToken) requete.getAttribute(CsrfToken.class.getName());
        return post(url).session(session).param(csrf.getParameterName(), csrf.getToken());
    }
}
