
package tn.iit.gestionstages.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.http.HttpMethod;

import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;


import org.springframework.security.web.SecurityFilterChain;

import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.DatabaseUserDetailsService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ===== CONFIGURATION DES ACCES =====

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth

                // Ressources publiques
                .requestMatchers(
                    "/",
                    "/login",
                    "/error",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/favicon.ico"
                ).permitAll()

                // Dashboard pour les utilisateurs connectés
                .requestMatchers("/dashboard")
                    .authenticated()

                .requestMatchers(
                    "/mes-stages",
                    "/mes-stages/**"
                ).hasRole("ENSEIGNANT")

                .requestMatchers(
                    HttpMethod.POST,
                    "/mon-stage/*/livrables"
                ).hasRole("ETUDIANT")

                .requestMatchers(
                    HttpMethod.GET,
                    "/mon-stage",
                    "/mon-stage/**"
                ).hasRole("ETUDIANT")

                // Lecture et création du suivi : ADMIN ou enseignant propriétaire.
                .requestMatchers(
                    HttpMethod.GET,
                    "/stages/*/reunions",
                    "/stages/*/reunions/nouveau",
                    "/stages/*/observations",
                    "/stages/*/observations/nouveau"
                ).hasAnyRole("ADMIN", "ENSEIGNANT")

                .requestMatchers(
                    HttpMethod.POST,
                    "/stages/*/reunions",
                    "/stages/*/observations"
                ).hasAnyRole("ADMIN", "ENSEIGNANT")

                // Première étape :
                // seul ADMIN gère les modules existants
                .anyRequest()
                    .hasRole("ADMIN")
            )

            // Login fourni par Spring Security
                .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/dashboard", true)
                .permitAll()
            )

            // Déconnexion
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

            return http.build();


    }

    // ===== ENCODAGE DES MOTS DE PASSE =====

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UtilisateurRepository utilisateurs) {
        return new DatabaseUserDetailsService(utilisateurs);
    }
}
