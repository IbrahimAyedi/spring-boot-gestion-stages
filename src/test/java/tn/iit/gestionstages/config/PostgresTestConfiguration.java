package tn.iit.gestionstages.config;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    private final String schema = "sf_test_" + java.util.UUID.randomUUID().toString().replace("-", "");
    private static final String BASE = "gestion_stages_test";
    private static final String ROLE = "gestion_stages_test_app";

    // Ce verrou reste détenu jusqu'à la fermeture de JPA et à la suppression de son schéma.
    @Bean(destroyMethod = "close")
    Connection verrouPostgresTest() throws SQLException {
        Connection connexion = sourceDeTest().getConnection();
        try {
            PostgresLocalConfiguration.verifierDestination(connexion, BASE, ROLE);
            try (var requete = connexion.createStatement();
                 var resultat = requete.executeQuery("select pg_try_advisory_lock(20262027, 2)")) {
                if (!resultat.next() || !resultat.getBoolean(1)) {
                    throw new IllegalStateException("La base de test est déjà utilisée.");
                }
            }
            try (var requete = connexion.createStatement();
                 var resultat = requete.executeQuery("""
                     select exists (
                         select 1 from pg_namespace
                         where nspname not in ('public', 'information_schema') and nspname !~ '^pg_' and nspname !~ '^sf_test_[a-f0-9]{32}$'
                     ) or exists (
                         select 1 from pg_class c join pg_namespace n on n.oid = c.relnamespace
                         where n.nspname = 'public'
                     ) or exists (
                         select 1 from pg_proc p join pg_namespace n on n.oid = p.pronamespace
                         where n.nspname = 'public'
                     ) or exists (
                         select 1 from pg_type t join pg_namespace n on n.oid = t.typnamespace
                         where n.nspname = 'public'
                     )
                     """)) {
                if (!resultat.next() || resultat.getBoolean(1)) {
                    throw new IllegalStateException("La base de test doit être vide avant l'initialisation JPA.");
                }
            }
            try (var requete = connexion.createStatement()) {
                requete.execute("create schema " + schema);
            }
            return connexion;
        } catch (SQLException | RuntimeException exception) {
            try {
                connexion.close();
            } catch (SQLException erreurFermeture) {
                exception.addSuppressed(erreurFermeture);
            }
            throw exception;
        }
    }

    @Bean
    @DependsOn("verrouPostgresTest")
    DataSource dataSource() {
        var source = sourceDeTest();
        source.setSchema(schema);
        return source;
    }

    private org.springframework.jdbc.datasource.DriverManagerDataSource sourceDeTest() {
        var source = (org.springframework.jdbc.datasource.DriverManagerDataSource)
                PostgresLocalConfiguration.sourceLocale(BASE, ROLE, "GESTION_STAGES_TEST_DB_PASSWORD");
        int port = Integer.parseInt(System.getenv().getOrDefault("STAGEFLOW_TEST_PORT", "5432"));
        source.setUrl("jdbc:postgresql://127.0.0.1:" + port + "/" + BASE);
        return source;
    }
}
