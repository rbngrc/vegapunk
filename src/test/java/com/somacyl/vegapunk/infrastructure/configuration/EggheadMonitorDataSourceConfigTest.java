package com.somacyl.vegapunk.infrastructure.configuration;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La fuente secundaria de monitorizacion esta apagada por defecto: sin ella,
 * Vegapunk sigue declarando SIN_PERMISO los historiales ajenos en lugar de
 * abrir un acceso nuevo sin aprobacion.
 */
class EggheadMonitorDataSourceConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(EggheadMonitorDataSourceConfig.class);

    @Test
    void sinActivarNoSeCreaLaFuenteSecundaria() {
        runner.run(contexto -> assertThat(contexto)
                .doesNotHaveBean(EggheadMonitorDataSourceConfig.BEAN_NAME));
    }

    @Test
    void activadaSeCreaComoSoloLecturaConLasCredencialesDelEntorno() {
        runner.withPropertyValues(
                "egghead.monitor.db.enabled=true",
                "egghead.monitor.db.url=jdbc:h2:mem:egghead-monitor-activo;DB_CLOSE_DELAY=-1",
                "egghead.monitor.db.username=monitor_solo_lectura",
                "egghead.monitor.db.password=secreto-de-prueba",
                "egghead.monitor.db.driver-class-name=org.h2.Driver")
                .run(contexto -> {
                    assertThat(contexto)
                            .hasBean(EggheadMonitorDataSourceConfig.BEAN_NAME);
                    HikariDataSource fuente = contexto.getBean(
                            EggheadMonitorDataSourceConfig.BEAN_NAME, HikariDataSource.class);
                    assertThat(fuente.isReadOnly()).isTrue();
                    assertThat(fuente.getUsername()).isEqualTo("monitor_solo_lectura");
                    assertThat(fuente.getJdbcUrl())
                            .contains("egghead-monitor-activo");
                });
    }

    @Test
    void activadaSinUrlPropiaReutilizaLaPrincipal() {
        runner.withPropertyValues(
                "egghead.monitor.db.enabled=true",
                "spring.datasource.url=jdbc:h2:mem:egghead-monitor-respaldo;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "egghead.monitor.db.driver-class-name=org.h2.Driver")
                .run(contexto -> {
                    HikariDataSource fuente = contexto.getBean(
                            EggheadMonitorDataSourceConfig.BEAN_NAME, HikariDataSource.class);
                    assertThat(fuente.getJdbcUrl()).contains("egghead-monitor-respaldo");
                });
    }
}
