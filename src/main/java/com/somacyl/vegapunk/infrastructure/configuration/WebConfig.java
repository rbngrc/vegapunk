package com.somacyl.vegapunk.infrastructure.configuration;

import com.somacyl.vegapunk.infrastructure.security.SesionInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuracion web compartida: CORS centralizado y sesion administrativa.
 *
 * El CORS sale de una propiedad para no tener origenes hardcodeados en cada
 * controlador. Por defecto incluye el puerto de Egghead (5174) y los de los
 * frontends existentes, que conservan su comportamiento.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${egghead.cors.allowed-origins:http://localhost:5174,http://localhost:5173,http://localhost:3000,http://localhost:8080}")
    private String[] origenesPermitidos;

    private final SesionInterceptor sesionInterceptor;

    public WebConfig(SesionInterceptor sesionInterceptor) {
        this.sesionInterceptor = sesionInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(origenesPermitidos)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(sesionInterceptor).addPathPatterns("/api/**");
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
