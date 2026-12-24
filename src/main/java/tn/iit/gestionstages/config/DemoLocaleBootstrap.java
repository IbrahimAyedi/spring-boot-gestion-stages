package tn.iit.gestionstages.config;

import java.time.LocalDate;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Entreprise;
import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.EtapeStage.StatutEtape;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.entity.Reunion;
import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.EntrepriseRepository;
import tn.iit.gestionstages.repository.EtapeStageRepository;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.LivrableRepository;
import tn.iit.gestionstages.repository.ObservationRepository;
import tn.iit.gestionstages.repository.ReunionRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@Component
@Profile("(local | docker) & !test")
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
class DemoLocaleBootstrap implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoLocaleBootstrap.class);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encodeur;
    private final UtilisateurRepository utilisateurs;
    private final EnseignantRepository enseignants;
    private final EtudiantRepository etudiants;
    private final EntrepriseRepository entreprises;
    private final StageRepository stages;
    private final EtapeStageRepository etapes;
    private final ReunionRepository reunions;
    private final ObservationRepository observations;
    private final LivrableRepository livrables;
    private final String motDePasseAdmin;
    private final String motDePasseEnseignant;
    private final String motDePasseEtudiant;

    DemoLocaleBootstrap(
            JdbcTemplate jdbc, PasswordEncoder encodeur, UtilisateurRepository utilisateurs,
            EnseignantRepository enseignants, EtudiantRepository etudiants,
            EntrepriseRepository entreprises, StageRepository stages, EtapeStageRepository etapes,
            ReunionRepository reunions, ObservationRepository observations, LivrableRepository livrables,
            @Value("${GESTION_STAGES_DEMO_ADMIN_PASSWORD:}") String motDePasseAdmin,
            @Value("${GESTION_STAGES_DEMO_ENSEIGNANT_PASSWORD:}") String motDePasseEnseignant,
            @Value("${GESTION_STAGES_DEMO_ETUDIANT_PASSWORD:}") String motDePasseEtudiant) {
        this.jdbc = jdbc;
        this.encodeur = encodeur;
        this.utilisateurs = utilisateurs;
        this.enseignants = enseignants;
        this.etudiants = etudiants;
        this.entreprises = entreprises;
        this.stages = stages;
        this.etapes = etapes;
        this.reunions = reunions;
        this.observations = observations;
        this.livrables = livrables;
        this.motDePasseAdmin = motDePasseAdmin;
        this.motDePasseEnseignant = motDePasseEnseignant;
        this.motDePasseEtudiant = motDePasseEtudiant;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Deux lancements locaux ne doivent pas amorcer le même jeu de données.
        jdbc.execute("select pg_advisory_xact_lock(20262027, 1)");
        if (utilisateurs.count() > 0 || enseignants.count() > 0 || etudiants.count() > 0
                || entreprises.count() > 0 || stages.count() > 0 || etapes.count() > 0
                || reunions.count() > 0 || observations.count() > 0 || livrables.count() > 0) {
            LOG.info("Démo locale ignorée : des données sont déjà présentes.");
            return;
        }

        if (motDePasseAdmin.isBlank() || motDePasseEnseignant.isBlank() || motDePasseEtudiant.isBlank()) {
            throw new IllegalStateException("Renseigner les trois variables GESTION_STAGES_DEMO_*_PASSWORD.");
        }

        utilisateurs.save(compte("demo-admin", motDePasseAdmin, RoleUtilisateur.ADMIN));
        creerStageDemo(1, "Portail de suivi fictif");
        creerStageDemo(2, "Tableau de bord fictif");
        creerEtudiantDemo(3);
        LOG.info("Démo locale initialisée.");
    }

    private void creerStageDemo(int numero, String sujet) {
        Enseignant enseignant = new Enseignant();
        enseignant.setPrenom("Enseignant " + numero);
        enseignant.setNom("Démo");
        enseignant.setEmail("enseignant" + numero + "@example.invalid");
        enseignant = enseignants.save(enseignant);

        Utilisateur encadrant = compte(
            "demo-enseignant-" + numero, motDePasseEnseignant, RoleUtilisateur.ENSEIGNANT
        );
        encadrant.setEnseignant(enseignant);
        utilisateurs.save(encadrant);

        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Entreprise fictive " + numero);
        entreprise = entreprises.save(entreprise);

        LocalDate debut = LocalDate.of(2026, 11, 2).plusWeeks(numero - 1);
        Stage stage = new Stage();
        stage.setSujet(sujet);
        stage.setEtudiant(creerEtudiantDemo(numero));
        stage.setEnseignant(enseignant);
        stage.setEntreprise(entreprise);
        stage.setDateDebut(debut);
        stage.setDateFin(debut.plusMonths(3));
        ajouterSuivi(stages.save(stage), debut);
    }

    private Etudiant creerEtudiantDemo(int numero) {
        Etudiant etudiant = new Etudiant();
        etudiant.setMatricule(String.format(Locale.ROOT, "%06d", numero));
        etudiant.setPrenom("Étudiant " + numero);
        etudiant.setNom("Démo");
        etudiant.setEmail("etudiant" + numero + "@example.invalid");
        etudiant.setFiliere("Informatique");
        etudiant = etudiants.save(etudiant);

        Utilisateur stagiaire = compte(
            "demo-etudiant-" + numero, motDePasseEtudiant, RoleUtilisateur.ETUDIANT
        );
        stagiaire.setEtudiant(etudiant);
        utilisateurs.save(stagiaire);
        return etudiant;
    }

    private Utilisateur compte(String identifiant, String motDePasse, RoleUtilisateur role) {
        return InitialUsersBootstrap.nouveauCompte(identifiant, encodeur.encode(motDePasse), role);
    }

    private void ajouterSuivi(Stage stage, LocalDate debut) {
        EtapeStage cadrage = new EtapeStage();
        cadrage.setTitre("Cadrage du sujet");
        cadrage.setOrdre(1);
        cadrage.setCommentaireAvancement("Périmètre et objectifs définis.");
        cadrage.setStatut(StatutEtape.VALIDEE);
        cadrage.setDateValidation(debut.plusDays(4));
        cadrage.setStage(stage);
        etapes.save(cadrage);

        EtapeStage realisation = new EtapeStage();
        realisation.setTitre("Réalisation du prototype");
        realisation.setOrdre(2);
        realisation.setStatut(StatutEtape.A_FAIRE);
        realisation.setStage(stage);
        etapes.save(realisation);

        Reunion reunion = new Reunion();
        reunion.setSujet("Premier suivi");
        reunion.setDateReunion(debut.plusDays(4).atTime(10, 0));
        reunion.setCompteRendu("Périmètre convenu pour le prototype fictif.");
        reunion.setStage(stage);
        reunions.save(reunion);

        Observation observation = new Observation();
        observation.setContenu("Les objectifs sont définis.");
        observation.setRecommandation("Préparer une première version pour la prochaine réunion.");
        observation.setDateObservation(debut.plusDays(4).atTime(10, 30));
        observation.setStage(stage);
        observations.save(observation);

        Livrable livrable = new Livrable();
        livrable.setTitre("Note de cadrage");
        livrable.setDescription("Description fictive du périmètre et des objectifs.");
        livrable.setDateDepot(debut.plusDays(3).atTime(14, 0));
        livrable.setStage(stage);
        livrables.save(livrable);
    }
}
