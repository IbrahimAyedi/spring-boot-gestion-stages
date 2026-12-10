
package tn.iit.gestionstages.config;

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
import tn.iit.gestionstages.repository.UtilisateurRepository;

@Component
@Profile("!local & !test")
@ConditionalOnProperty(
    name = "app.bootstrap.users",
    havingValue = "true"
)
public class InitialUsersBootstrap implements ApplicationRunner {

    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Value("${APP_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${APP_ENSEIGNANT_PASSWORD:}")
    private String enseignantPassword;

    @Value("${APP_ETUDIANT_PASSWORD:}")
    private String etudiantPassword;

    public InitialUsersBootstrap(
            UtilisateurRepository repository,
            PasswordEncoder passwordEncoder) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (repository.count() != 0) {
            System.out.println(
                "Bootstrap ignoré : table utilisateurs non vide."
            );
            return;
        }

        verifierPassword(adminPassword, "ADMIN");
        verifierPassword(enseignantPassword, "ENSEIGNANT");
        verifierPassword(etudiantPassword, "ETUDIANT");

        creerUtilisateur(
            "admin",
            adminPassword,
            RoleUtilisateur.ADMIN
        );

        creerUtilisateur(
            "enseignant",
            enseignantPassword,
            RoleUtilisateur.ENSEIGNANT
        );

        creerUtilisateur(
            "etudiant",
            etudiantPassword,
            RoleUtilisateur.ETUDIANT
        );

        System.out.println(
            "Bootstrap terminé : 3 utilisateurs créés."
        );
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

    private void creerUtilisateur(
            String username,
            String password,
            RoleUtilisateur role) {

        repository.save(nouveauCompte(username, passwordEncoder.encode(password), role));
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
