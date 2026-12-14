package com.somacyl.vegapunk;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.flyway.FlywayProperties;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class FlywayProfilePropertiesTest {

    @Test
    void elPerfilPostgresNoHeredaAjustesPeligrososDelPerfilLegacy() throws IOException {
        Map<String, Object> propiedades = new LinkedHashMap<>();
        cargar("application.properties", propiedades);
        cargar("application-postgres.properties", propiedades);

        MutablePropertySources sources = new MutablePropertySources();
        sources.addLast(new MapPropertySource("test", propiedades));
        Binder binder = new Binder(ConfigurationPropertySources.from(sources));

        FlywayProperties flyway = binder.bind("spring.flyway", Bindable.of(FlywayProperties.class)).get();

        assertThat(flyway.isOutOfOrder()).isFalse();
        assertThat(flyway.getIgnoreMigrationPatterns()).isEmpty();
    }

    private static void cargar(String recurso, Map<String, Object> destino) throws IOException {
        Properties properties = new Properties();
        Path ruta = Path.of("src", "main", "resources", recurso);
        assertThat(ruta).as(recurso).exists();
        try (InputStream in = Files.newInputStream(ruta)) {
            properties.load(in);
        }
        properties.forEach((clave, valor) -> destino.put((String) clave, valor));
    }
}
