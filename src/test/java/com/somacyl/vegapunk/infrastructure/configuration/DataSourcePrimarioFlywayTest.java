package com.somacyl.vegapunk.infrastructure.configuration;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Con {@code egghead.monitor.db.enabled=true} conviven dos DataSources:
 * el principal (@Primary, spring.datasource.*) y el de monitorizacion.
 * Flyway y JPA deben usar el principal; el secundario solo lo consulta
 * EstadoEcosistemaService para los historiales ajenos.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dsprimario;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=primario_user",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/test-flyway",
        "egghead.monitor.db.enabled=true",
        "egghead.monitor.db.url=jdbc:h2:mem:dsmonitor;DB_CLOSE_DELAY=-1",
        "egghead.monitor.db.username=monitor_user",
        "egghead.monitor.db.password=",
        "egghead.monitor.db.driver-class-name=org.h2.Driver"
})
class DataSourcePrimarioFlywayTest {

    @Autowired
    private ApplicationContext contexto;

    @Test
    void principalEsElDeSpringDatasourceYMonitorEsElSecundario() {
        // Por tipo resuelve el @Primary; el secundario solo sale por nombre.
        HikariDataSource principal = contexto.getBean(HikariDataSource.class);
        HikariDataSource monitor = contexto.getBean(
                EggheadMonitorDataSourceConfig.BEAN_NAME, HikariDataSource.class);

        assertThat(principal).isNotSameAs(monitor);
        assertThat(principal.getJdbcUrl()).contains("dsprimario");
        assertThat(principal.getUsername()).isEqualTo("primario_user");

        assertThat(monitor.getJdbcUrl()).contains("dsmonitor");
        assertThat(monitor.getUsername()).isEqualTo("monitor_user");
        assertThat(monitor.isReadOnly()).isTrue();
    }

    @Test
    void flywayUsaExclusivamenteElPrincipal() {
        DataSource principal = contexto.getBean(DataSource.class);
        Flyway flyway = contexto.getBean(Flyway.class);

        assertThat(flyway.getConfiguration().getDataSource()).isSameAs(principal);

        JdbcTemplate jdbcPrincipal = new JdbcTemplate(principal);
        // Entrecomillado: Flyway crea el historial en minusculas tambien en H2.
        Integer aplicadas = jdbcPrincipal.queryForObject(
                "SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"success\" = TRUE", Integer.class);
        // Baseline + nuestra migracion de prueba.
        assertThat(aplicadas).isGreaterThanOrEqualTo(1);
        jdbcPrincipal.execute("SELECT id FROM prueba_flyway");

        // En el secundario no se ha aplicado ninguna migracion.
        DataSource monitor = contexto.getBean(EggheadMonitorDataSourceConfig.BEAN_NAME, DataSource.class);
        JdbcTemplate jdbcMonitor = new JdbcTemplate(monitor);
        assertThatThrownBy(() -> jdbcMonitor.queryForObject(
                "SELECT COUNT(*) FROM \"flyway_schema_history\"", Integer.class))
                .hasMessageContaining("flyway_schema_history");
    }
}
