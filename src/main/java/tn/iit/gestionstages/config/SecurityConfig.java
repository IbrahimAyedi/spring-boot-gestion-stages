
package tn.iit.gestionstages.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.session.HttpSessionEventPublisher;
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
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.iit.gestionstages.exception.GlobalExceptionHandler.ApiError;

import tn.iit.gestionstages.repository.UtilisateurRepository;
import tn.iit.gestionstages.service.DatabaseUserDetailsService;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SessionRegistry sessions() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher sessionEvents() {
        return new HttpSessionEventPublisher();
    }

    // ===== CONFIGURATION DES ACCES =====

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JsonMapper json, SessionRegistry registry) throws Exception {
        var matcher = PathPatternRequestMatcher.withDefaults();
        var routesApi = matcher.matcher("/api/**");
        var pageAccueil = matcher.matcher("/");
        var ressourcesStatiques = new OrRequestMatcher(
            matcher.matcher("/css/**"),
            matcher.matcher("/js/**"),
            matcher.matcher("/images/**"),
            matcher.matcher("/favicon.ico")
        );
        var refusSsr = new AccessDeniedHandlerImpl();
        http
            .sessionManagement(s -> s.maximumSessions(-1).sessionRegistry(registry)
                .expiredSessionStrategy(event -> {
                    if (routesApi.matches(event.getRequest())) {
                        event.getResponse().sendError(401);
                    } else {
                        event.getResponse().sendRedirect("/login");
                    }
                }))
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

                .requestMatchers(HttpMethod.GET, "/api/me", "/api/session/csrf")
                    .hasAnyRole("ADMIN", "ENSEIGNANT", "ETUDIANT")
                .requestMatchers(HttpMethod.GET, "/api/enseignant/stages", "/api/enseignant/stages/*")
                    .hasRole("ENSEIGNANT")
                .requestMatchers(HttpMethod.GET, "/api/etudiant/stages", "/api/etudiant/stages/*")
                    .hasRole("ETUDIANT")
                .requestMatchers(HttpMethod.POST, "/api/enseignant/stages/*/etapes/*/valider")
                    .hasRole("ENSEIGNANT")
                .requestMatchers(HttpMethod.POST, "/api/etudiant/stages/*/etapes/*/declarer",
                    "/api/etudiant/stages/*/livrables")
                    .hasRole("ETUDIANT")

                .requestMatchers(HttpMethod.GET, "/api/stages/*/etapes", "/api/stages/*/etapes/*",
                    "/api/stages/*/observations", "/api/stages/*/observations/*")
                    .hasAnyRole("ADMIN", "ENSEIGNANT", "ETUDIANT")
                .requestMatchers(HttpMethod.GET, "/api/stages/*/livrables", "/api/stages/*/livrables/*")
                    .hasAnyRole("ADMIN", "ETUDIANT")
                .requestMatchers(HttpMethod.GET, "/api/stages/*/reunions", "/api/stages/*/reunions/*")
                    .hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers(HttpMethod.POST, "/api/stages/*/reunions", "/api/stages/*/observations")
                    .hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers(HttpMethod.PUT, "/api/stages/*/reunions/*")
                    .hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers(HttpMethod.DELETE, "/api/stages/*/reunions/*")
                    .hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers("/api/stages", "/api/stages/**")
                    .hasRole("ADMIN")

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
                        ApiError.de(status, "Authentification requise."));
                }, routesApi)
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"),
                    AnyRequestMatcher.INSTANCE)
                .accessDeniedHandler((request, response, exception) -> {
                    if (!routesApi.matches(request)) {
                        refusSsr.handle(request, response, exception);
                        return;
                    }
                    HttpStatus status = HttpStatus.FORBIDDEN;
                    response.setStatus(status.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    json.writeValue(response.getOutputStream(), ApiError.de(status, "Accès interdit."));
                })
            )

            // Protection CSRF conservée (XorCsrfTokenRequestAttributeHandler) avec matérialisation avant commit SSR
            .csrf(csrf -> csrf
                .csrfTokenRequestHandler(new XorCsrfTokenRequestAttributeHandler())
            )
            .addFilterAfter(initialiserCsrfAvantRendu(routesApi, ressourcesStatiques, pageAccueil),
                AuthorizationFilter.class)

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

    private static OncePerRequestFilter initialiserCsrfAvantRendu(
            RequestMatcher routesApi,
            RequestMatcher ressourcesStatiques,
            RequestMatcher pageAccueil) {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                return (!HttpMethod.GET.matches(request.getMethod())
                            && !HttpMethod.HEAD.matches(request.getMethod()))
                        || ressourcesStatiques.matches(request)
                        || routesApi.matches(request)
                        || pageAccueil.matches(request);
            }

            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain filterChain)
                    throws ServletException, IOException {
                // Garantit la création de session et l'écriture du cookie avant le tampon Tomcat (8 Ko).
                CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
                if (csrfToken != null && !response.isCommitted()) {
                    csrfToken.getToken();
                }
                filterChain.doFilter(request, response);
            }
        };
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
