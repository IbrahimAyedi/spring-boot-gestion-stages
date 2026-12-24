package tn.iit.gestionstages.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import javax.sql.DataSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration(proxyBeanMethods = false)
@Profile("local & !test")
class PostgresLocalConfiguration {

    @Bean
    DataSource dataSource() throws SQLException {
        String base = "gestion_stages_dev";
        String role = "gestion_stages_dev_app";
        DataSource source = sourceLocale(base, role, "GESTION_STAGES_DEV_DB_PASSWORD");
        try (Connection connexion = source.getConnection()) {
            verifierDestination(connexion, base, role);
        }
        return source;
    }

    static DataSource sourceLocale(String base, String role, String variableMotDePasse) {
        String motDePasse = System.getenv(variableMotDePasse);
        if (motDePasse == null || motDePasse.isBlank()) {
            throw new IllegalStateException("Variable requise : " + variableMotDePasse);
        }

        DriverManagerDataSource source = new DriverManagerDataSource(
            "jdbc:postgresql://127.0.0.1:5432/" + base, role, motDePasse
        );
        Properties options = new Properties();
        options.setProperty("connectTimeout", "5");
        source.setConnectionProperties(options);
        return source;
    }

    static void verifierDestination(Connection connexion, String base, String role)
            throws SQLException {
        try (var requete = connexion.createStatement();
             var resultat = requete.executeQuery("""
                 select current_database(), current_user, session_user, inet_server_port()
                 """)) {
            if (!resultat.next()
                    || !base.equals(resultat.getString(1))
                    || !role.equals(resultat.getString(2))
                    || !role.equals(resultat.getString(3))
                    || resultat.getInt(4) != 5432) {
                throw new IllegalStateException("Destination PostgreSQL inattendue pour " + base);
            }
        }
    }
}
