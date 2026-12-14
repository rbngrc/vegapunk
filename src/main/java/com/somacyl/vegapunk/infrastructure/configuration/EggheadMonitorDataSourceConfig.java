package com.somacyl.vegapunk.infrastructure.configuration;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;

/**
 * Fuente de datos secundaria y de solo lectura para que Egghead pueda leer los
 * historiales Flyway de Franky y de Robin.
 *
 * <p>Esta desactivada por defecto ({@code egghead.monitor.db.enabled=false}) y
 * solo se crea si se activa explicitamente. Sin ella, el monitor usa la fuente
 * principal y los historiales ajenos se clasifican {@code SIN_PERMISO} /
 * {@code NO_DISPONIBLE}, sin inventar datos.</p>
 *
 * <p>Activarla exige que un DBA haya aplicado antes
 * {@code deploy/sql/04_egghead_monitor.sql} (crea el rol {@code egghead_monitor})
 * y que las credenciales lleguen por variables de entorno. El script esta
 * preparado pero <strong>no ejecutado</strong>: conceder esos permisos requiere
 * aprobacion explicita.</p>
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "egghead.monitor.db", name = "enabled", havingValue = "true")
public class EggheadMonitorDataSourceConfig {

    public static final String BEAN_NAME = "monitorDataSource";

    @Bean(BEAN_NAME)
    public DataSource monitorDataSource(Environment entorno) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(propiedad(entorno, "egghead.monitor.db.url", "spring.datasource.url"));
        config.setUsername(propiedad(entorno, "egghead.monitor.db.username", "spring.datasource.username"));
        config.setPassword(propiedad(entorno, "egghead.monitor.db.password", "spring.datasource.password"));

        String driver = entorno.getProperty("egghead.monitor.db.driver-class-name", "");
        if (driver != null && !driver.isBlank()) {
            config.setDriverClassName(driver.trim());
        }

        config.setPoolName("egghead-monitor");
        config.setMaximumPoolSize(2);
        config.setMinimumIdle(0);
        // Solo lectura a nivel de pool: el monitor nunca escribe.
        config.setReadOnly(true);
        config.setConnectionTimeout(entorno.getProperty("egghead.monitor.db.connection-timeout-ms",
                Long.class, 3000L));
        // Un fallo de conexion al arrancar no debe tumbar Vegapunk: el estado se
        // degrada a SIN_PERMISO/ERROR en tiempo de consulta.
        config.setInitializationFailTimeout(-1);

        return new HikariDataSource(config);
    }

    /** Lee la propiedad de monitorizacion o, si viene vacia, la de la BBDD principal. */
    private static String propiedad(Environment entorno, String propia, String respaldo) {
        String valor = entorno.getProperty(propia);
        if (valor == null || valor.isBlank()) {
            valor = entorno.getProperty(respaldo);
        }
        return valor == null ? "" : valor;
    }
}
