package tn.iit.gestionstages.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.dto.CompteRequest;
import tn.iit.gestionstages.repository.UtilisateurRepository;

public class DatabaseUserDetailsService implements UserDetailsService {
    private final UtilisateurRepository utilisateurs;

    public DatabaseUserDetailsService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String normalise = CompteRequest.normaliser(username);
        Utilisateur utilisateur = utilisateurs.findByUsername(username)
            .or(() -> username.contains("@") && !username.equals(normalise)
                    ? utilisateurs.findByUsername(normalise) : java.util.Optional.empty())
            .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));

        return User.withUsername(utilisateur.getUsername())
            .password(utilisateur.getPasswordHash())
            .roles(utilisateur.getRole().name())
            .disabled(!utilisateur.isActif())
            .build();
    }
}
