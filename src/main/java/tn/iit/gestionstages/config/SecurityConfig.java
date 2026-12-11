
package tn.iit.gestionstages.config;

import java.nio.charset.StandardCharsets;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;


import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import tn.iit.gestionstages.exception.GlobalExceptionHandler.ApiError;

import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.DatabaseUserDetailsService;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ===== CONFIGURATION DES ACCES =====

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JsonMapper json) throws Exception {
        var routesApi = PathPatternRequestMatcher.withDefaults().matcher("/api/**");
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
                    "/mon-stage/*/livrables",
                    "/mon-stage/*/etapes/*/declarer"
                ).hasRole("ETUDIANT")

                .requestMatchers(HttpMethod.GET, "/stages/*/etapes")
                    .hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers(HttpMethod.POST, "/stages/*/etapes/*/valider")
                    .hasRole("ENSEIGNANT")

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
                    "/stages/*/reunions/*/modifier",
                    "/stages/*/observations",
                    "/stages/*/observations/nouveau"
                ).hasAnyRole("ADMIN", "ENSEIGNANT")

                .requestMatchers(
                    HttpMethod.POST,
                    "/stages/*/reunions",
                    "/stages/*/reunions/*/modifier",
                    "/stages/*/reunions/*/supprimer",
                    "/stages/*/observations"
                ).hasAnyRole("ADMIN", "ENSEIGNANT")

                // Première étape :
                // seul ADMIN gère les modules existants
                .anyRequest()
                    .hasRole("ADMIN")
            )

            .exceptionHandling(exceptions -> exceptions
                .defaultAuthenticationEntryPointFor((request, response, exception) -> {
                    HttpStatus status = HttpStatus.UNAUTHORIZED;
                    response.setStatus(status.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    json.writeValue(response.getOutputStream(),
                        ApiError.de(status, "Authentification requise. Connectez-vous avec le compte ADMIN."));
                }, routesApi)
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"),
                    AnyRequestMatcher.INSTANCE)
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
