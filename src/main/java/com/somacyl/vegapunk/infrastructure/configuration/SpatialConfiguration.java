package com.somacyl.vegapunk.infrastructure.configuration;

import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpatialConfiguration {

    /**
     * Crea una factoría de geometrías estándar con el SRID 4326 (WGS84).
     */
    @Bean
    public GeometryFactory geometryFactory() {
        return new GeometryFactory(new PrecisionModel(), 4326);
    }

    /**
     * Crea un lector de WKT (Well-Known Text) configurado con nuestra factoría de geometrías.
     */
    @Bean
    public WKTReader wktReader(GeometryFactory geometryFactory) {
        return new WKTReader(geometryFactory);
    }

    /**
     * Crea un escritor de WKT para convertir objetos Geometry de vuelta a String.
     */
    @Bean
    public WKTWriter wktWriter() {
        return new WKTWriter();
    }
}