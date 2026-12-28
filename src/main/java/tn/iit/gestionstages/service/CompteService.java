package tn.iit.gestionstages.service;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Validator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tn.iit.gestionstages.dto.CompteRequest;
import tn.iit.gestionstages.entity.*;
import tn.iit.gestionstages.exception.*;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@Service
@Transactional
public class CompteService {
    private final EtudiantService etudiants;
    private final EnseignantService enseignants;
    private final UtilisateurRepository comptes;
    private final PasswordEncoder encoder;
    private final Validator validator;
    private final EntityManager em;
    private final SessionRegistry sessions;

    public CompteService(EtudiantService etudiants, EnseignantService enseignants,
            UtilisateurRepository comptes, PasswordEncoder encoder, Validator validator,
            EntityManager em, SessionRegistry sessions) {
        this.etudiants = etudiants;
        this.enseignants = enseignants;
        this.comptes = comptes;
        this.encoder = encoder;
        this.validator = validator;
        this.em = em;
        this.sessions = sessions;
    }

    public Etudiant ajouterEtudiant(Etudiant fiche, String secret, String confirmation) {
        fiche.setEmail(CompteRequest.normaliser(fiche.getEmail()));
        Etudiant saved = etudiants.ajouterEtudiant(fiche);
        creer(saved, saved.getEmail(), secret, confirmation);
        return saved;
    }

    public Enseignant ajouterEnseignant(Enseignant fiche, String secret, String confirmation) {
        fiche.setEmail(CompteRequest.normaliser(fiche.getEmail()));
        Enseignant saved = enseignants.ajouterEnseignant(fiche);
        creer(saved, saved.getEmail(), secret, confirmation);
        return saved;
    }

    public Etudiant modifierEtudiant(Long id, Etudiant fiche) {
        var actuel = verrouiller(Etudiant.class, id);
        fiche.setEmail(CompteRequest.normaliser(fiche.getEmail()));
        synchroniser(actuel, actuel.getEmail(), fiche.getEmail());
        return etudiants.modifierEtudiant(id, fiche);
    }

    public Enseignant modifierEnseignant(Long id, Enseignant fiche) {
        var actuel = verrouiller(Enseignant.class, id);
        fiche.setEmail(CompteRequest.normaliser(fiche.getEmail()));
        synchroniser(actuel, actuel.getEmail(), fiche.getEmail());
        return enseignants.modifierEnseignant(id, fiche);
    }

    private void synchroniser(Object fiche, String avant, String apres) {
        if (!avant.equals(apres)) {
            compte(fiche).filter(u -> u.getUsername().equals(avant))
                    .ifPresent(u -> renommer(u, apres));
        }
    }

    public void supprimerEtudiant(Long id, boolean confirme) {
        supprimerCompte(verrouiller(Etudiant.class, id), confirme);
        etudiants.supprimerEtudiant(id);
    }

    public void supprimerEnseignant(Long id, boolean confirme) {
        supprimerCompte(verrouiller(Enseignant.class, id), confirme);
        enseignants.supprimerEnseignant(id);
    }

    private void supprimerCompte(Object fiche, boolean confirme) {
        compte(fiche).ifPresent(u -> {
            if (!confirme) throw new BusinessConflictException("Confirmez la suppression de la fiche et du compte.");
            expirerApresCommit(u.getUsername());
            comptes.delete(u);
            comptes.flush();
        });
        // Le contrôle des stages reste dans les services de fiches. Un refus annule aussi la suppression du compte.
    }

    private <T> T verrouiller(Class<T> type, Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Identifiant de fiche invalide.");
        T fiche = em.find(type, id, LockModeType.PESSIMISTIC_WRITE);
        if (fiche == null) throw new ResourceNotFoundException("Fiche introuvable.");
        return fiche;
    }

    private Optional<Utilisateur> compte(Object fiche) {
        boolean etudiant = fiche instanceof Etudiant;
        var resultat = etudiant ? comptes.findByEtudiant_Id(((Etudiant) fiche).getId())
                : comptes.findByEnseignant_Id(((Enseignant) fiche).getId());
        resultat.ifPresent(u -> {
            if (etudiant ? u.getRole() != RoleUtilisateur.ETUDIANT || u.getEnseignant() != null
                    : u.getRole() != RoleUtilisateur.ENSEIGNANT || u.getEtudiant() != null) {
                throw new BusinessConflictException("Compte incompatible avec cette fiche.");
            }
        });
        return resultat;
    }

    public void gerer(String groupe, Long id, CompteRequest demande) {
        Object fiche = switch (groupe) {
            case "etudiants" -> verrouiller(Etudiant.class, id);
            case "enseignants" -> verrouiller(Enseignant.class, id);
            default -> throw new ResourceNotFoundException("Fiche introuvable.");
        };
        var existant = compte(fiche);
        if ("creer".equals(demande.action())) {
            if (existant.isPresent()) throw new DuplicateResourceException("Un compte est déjà associé à cette fiche.");
            creer(fiche, demande.email(), demande.motDePasse(), demande.confirmationMotDePasse());
            return;
        }
        var u = existant.orElseThrow(() -> new ResourceNotFoundException("Aucun compte associé."));
        switch (String.valueOf(demande.action())) {
            case "identifiant" -> renommer(u, demande.email());
            case "reinitialiser" -> {
                changerSecret(u, demande.motDePasse(), demande.confirmationMotDePasse());
                expirerApresCommit(u.getUsername());
            }
            case "activer" -> u.setActif(true);
            case "desactiver" -> {
                u.setActif(false);
                expirerApresCommit(u.getUsername());
            }
            default -> throw new IllegalArgumentException("Action invalide.");
        }
        comptes.flush();
    }

    private void creer(Object fiche, String email, String secret, String confirmation) {
        var u = new Utilisateur();
        u.setUsername(loginDisponible(email));
        changerSecret(u, secret, confirmation);
        if (fiche instanceof Etudiant etudiant) {
            u.setRole(RoleUtilisateur.ETUDIANT);
            u.setEtudiant(etudiant);
        } else {
            u.setRole(RoleUtilisateur.ENSEIGNANT);
            u.setEnseignant((Enseignant) fiche);
        }
        u.setActif(true);
        enregistrer(u);
    }

    private void enregistrer(Utilisateur u) {
        try {
            comptes.saveAndFlush(u);
        } catch (DataIntegrityViolationException ex) {
            if (!(ex.getMostSpecificCause() instanceof java.sql.SQLException sql)
                    || !"23505".equals(sql.getSQLState())) throw ex;
            throw new DuplicateResourceException("Adresse email ou fiche déjà associée à un compte.");
        }
    }

    private void renommer(Utilisateur u, String email) {
        String login = CompteRequest.normaliser(email);
        if (u.getUsername().equals(login)) return;
        expirerApresCommit(u.getUsername());
        u.setUsername(loginDisponible(login));
        enregistrer(u);
    }

    private String loginDisponible(String email) {
        String login = CompteRequest.normaliser(email);
        var erreurs = validator.validate(new CompteRequest.Identifiant(login));
        if (!erreurs.isEmpty()) throw new IllegalArgumentException(erreurs.iterator().next().getMessage());
        if (comptes.existsByUsernameIgnoreCase(login)) {
            throw new DuplicateResourceException("Cette adresse email est déjà utilisée.");
        }
        return login;
    }

    public static final class SecretInvalide extends IllegalArgumentException {
        private final String champ;

        private SecretInvalide(String champ, String message) {
            super(message);
            this.champ = champ;
        }

        public String champ() { return champ; }
    }

    static void validerSecret(String secret, String confirmation) {
        if (secret == null || secret.isBlank()) throw new SecretInvalide("motDePasse", "Le mot de passe est obligatoire.");
        if (secret.codePointCount(0, secret.length()) < 12)
            throw new SecretInvalide("motDePasse", "Le mot de passe doit contenir au moins 12 caractères.");
        if (secret.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new SecretInvalide("motDePasse", "Le mot de passe dépasse 72 octets UTF-8.");
        if (!secret.equals(confirmation)) throw new SecretInvalide("confirmationMotDePasse", "Les mots de passe ne correspondent pas.");
    }

    private void changerSecret(Utilisateur u, String secret, String confirmation) {
        validerSecret(secret, confirmation);
        u.setPasswordHash(encoder.encode(secret));
    }

    private void expirerApresCommit(String login) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                sessions.getAllPrincipals().stream()
                        .filter(p -> p instanceof UserDetails details && login.equals(details.getUsername()))
                        .flatMap(p -> sessions.getAllSessions(p, false).stream())
                        .forEach(session -> session.expireNow());
            }
        });
    }
}
