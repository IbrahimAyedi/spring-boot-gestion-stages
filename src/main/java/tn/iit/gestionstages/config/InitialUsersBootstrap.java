
package tn.iit.gestionstages.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.RoleUtilisateur;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@Component
@Profile("!local & !test")
@ConditionalOnProperty(
    name = "app.bootstrap.users",
    havingValue = "true"
)
public class InitialUsersBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialUsersBootstrap.class);

    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;

    private final EnseignantRepository enseignants;
    private final EtudiantRepository etudiants;
    private final Long enseignantId;
    private final Long etudiantId;
    private final String adminPassword;
    private final String enseignantPassword;
    private final String etudiantPassword;

    public InitialUsersBootstrap(
            UtilisateurRepository repository, PasswordEncoder passwordEncoder,
            EnseignantRepository enseignants, EtudiantRepository etudiants,
            @Value("${APP_ENSEIGNANT_ID:}") Long enseignantId,
            @Value("${APP_ETUDIANT_ID:}") Long etudiantId,
            @Value("${APP_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${APP_ENSEIGNANT_PASSWORD:}") String enseignantPassword,
            @Value("${APP_ETUDIANT_PASSWORD:}") String etudiantPassword) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.enseignants = enseignants;
        this.etudiants = etudiants;
        this.enseignantId = enseignantId;
        this.etudiantId = etudiantId;
        this.adminPassword = adminPassword;
        this.enseignantPassword = enseignantPassword;
        this.etudiantPassword = etudiantPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (repository.count() != 0) {
            log.info("Bootstrap ignoré : table utilisateurs non vide.");
            return;
        }

        verifierPassword(adminPassword, "ADMIN");
        verifierPassword(enseignantPassword, "ENSEIGNANT");
        verifierPassword(etudiantPassword, "ETUDIANT");

        // Les deux fiches doivent être désignées explicitement avant toute écriture.
        if (enseignantId == null || etudiantId == null) {
            throw new IllegalStateException("APP_ENSEIGNANT_ID et APP_ETUDIANT_ID sont requis.");
        }
        var enseignant = enseignants.findById(enseignantId)
                .orElseThrow(() -> new IllegalStateException("Fiche APP_ENSEIGNANT_ID introuvable."));
        var etudiant = etudiants.findById(etudiantId)
                .orElseThrow(() -> new IllegalStateException("Fiche APP_ETUDIANT_ID introuvable."));

        var admin = nouveauCompte("admin", passwordEncoder.encode(adminPassword), RoleUtilisateur.ADMIN);
        var encadrant = nouveauCompte("enseignant", passwordEncoder.encode(enseignantPassword), RoleUtilisateur.ENSEIGNANT);
        encadrant.setEnseignant(enseignant);
        var stagiaire = nouveauCompte("etudiant", passwordEncoder.encode(etudiantPassword), RoleUtilisateur.ETUDIANT);
        stagiaire.setEtudiant(etudiant);

        repository.save(admin);
        repository.save(encadrant);
        repository.save(stagiaire);

        log.info("Bootstrap terminé : 3 utilisateurs créés.");
    }

    private void verifierPassword(
            String password,
            String role) {

        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                "Mot de passe manquant pour " + role
            );
        }
    }

    static Utilisateur nouveauCompte(String username, String hash, RoleUtilisateur role) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(username);
        utilisateur.setPasswordHash(hash);
        utilisateur.setRole(role);
        utilisateur.setActif(true);
        return utilisateur;
    }
}
