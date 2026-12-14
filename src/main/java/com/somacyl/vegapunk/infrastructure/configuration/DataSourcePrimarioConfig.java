package com.somacyl.vegapunk.infrastructure.configuration;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * DataSource principal de Vegapunk, explicito y {@code @Primary}.
 *
 * <p>Asi, aunque exista el bean secundario {@code monitorDataSource} de
 * monitorizacion, Spring Boot no desactiva la configuracion del principal y
 * JPA/Hibernate y Flyway usan exclusivamente este (usuario
 * {@code vegapunk_app} via {@code spring.datasource.*}). Sin este bean, al
 * activar el monitor Boot dejaba de autoconfigurar el principal y Flyway
 * acababa usando el secundario contra el esquema propio.</p>
 *
 * <p>Se construye desde {@link DataSourceProperties} para conservar el mismo
 * comportamiento que la autoconfiguracion (incluida la base embebida cuando no
 * hay URL, como en los tests).</p>
 */
@Configuration(proxyBeanMethods = false)
public class DataSourcePrimarioConfig {

    @Bean
    @Primary
    public DataSource dataSource(DataSourceProperties propiedades) {
        return propiedades.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }
}
