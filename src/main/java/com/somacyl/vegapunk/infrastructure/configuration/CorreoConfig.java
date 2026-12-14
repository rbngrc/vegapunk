package com.somacyl.vegapunk.infrastructure.configuration;

import com.somacyl.vegapunk.application.notificaciones.CorreoSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura el emisor de correo solo desde variables de entorno
 * ({@code EGGHEAD_MAIL_*}). Si no hay host SMTP, se devuelve un emisor
 * no configurado: Vegapunk arranca igual y los envios quedan registrados
 * como NO_CONFIGURADO en lugar de perderse.
 */
@Configuration(proxyBeanMethods = false)
public class CorreoConfig {

    @Bean
    public CorreoSender correoSender(
            @Value("${egghead.mail.host:}") String host,
            @Value("${egghead.mail.port:587}") int puerto,
            @Value("${egghead.mail.username:}") String usuario,
            @Value("${egghead.mail.password:}") String clave,
            @Value("${egghead.mail.from:noreply@localhost}") String desde,
            @Value("${egghead.mail.from-name:Egghead}") String desdeNombre,
            @Value("${egghead.mail.tls:true}") boolean tls,
            @Value("${egghead.mail.ssl:false}") boolean ssl,
            @Value("${egghead.mail.timeout-ms:10000}") int timeoutMs) {
        if (host == null || host.isBlank()) {
            return new CorreoSender() {
                @Override
                public boolean configurado() {
                    return false;
                }

                @Override
                public Info info() {
                    return new Info(false, null, puerto, desde, tls, ssl);
                }

                @Override
                public void enviar(String para, String asunto, String cuerpoPlano) {
                    throw new IllegalStateException("SMTP no configurado");
                }
            };
        }
        return new CorreoSmtpSender(host, puerto, usuario, clave, desde, desdeNombre, tls, ssl, timeoutMs);
    }
}
