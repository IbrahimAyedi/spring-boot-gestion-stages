package tn.iit.gestionstages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import tn.iit.gestionstages.config.PostgresTestConfiguration;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never"
})
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class GestionStagesApplicationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void contextLoads() {
        assertThat(jdbc.queryForObject("select current_database()", String.class))
            .isEqualTo("gestion_stages_test");
        assertThat(jdbc.queryForObject("select current_user", String.class))
            .isEqualTo("gestion_stages_test_app");
        assertThat(jdbc.queryForObject("select count(*) from public.stages", Long.class)).isZero();
    }

}
