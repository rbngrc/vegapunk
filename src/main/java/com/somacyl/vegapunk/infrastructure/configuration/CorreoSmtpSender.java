package com.somacyl.vegapunk.infrastructure.configuration;

import com.somacyl.vegapunk.application.notificaciones.CorreoSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;

/**
 * Envio SMTP real construido desde variables de entorno
 * (EGGHEAD_MAIL_*). Nunca se incluyen credenciales en logs ni en la API.
 * No es un @Component: lo crea CorreoConfig solo cuando hay host SMTP.
 */
public class CorreoSmtpSender implements CorreoSender {

    private final JavaMailSenderImpl emisor;
    private final String desde;
    private final String desdeNombre;
    private final Info info;

    public CorreoSmtpSender(String host, int puerto, String usuario, String clave,
                            String desde, String desdeNombre, boolean tls, boolean ssl,
                            int timeoutMs) {
        this.emisor = new JavaMailSenderImpl();
        this.emisor.setHost(host);
        this.emisor.setPort(puerto);
        if (usuario != null && !usuario.isBlank()) {
            this.emisor.setUsername(usuario);
        }
        if (clave != null && !clave.isBlank()) {
            this.emisor.setPassword(clave);
        }
        var propiedades = this.emisor.getJavaMailProperties();
        propiedades.put("mail.transport.protocol", "smtp");
        propiedades.put("mail.smtp.auth", usuario != null && !usuario.isBlank() ? "true" : "false");
        propiedades.put("mail.smtp.connectiontimeout", String.valueOf(timeoutMs));
        propiedades.put("mail.smtp.timeout", String.valueOf(timeoutMs));
        propiedades.put("mail.smtp.writetimeout", String.valueOf(timeoutMs));
        if (tls) {
            propiedades.put("mail.smtp.starttls.enable", "true");
        }
        if (ssl) {
            propiedades.put("mail.smtp.ssl.enable", "true");
        }
        this.desde = desde;
        this.desdeNombre = desdeNombre;
        this.info = new Info(true, host, puerto, desde, tls, ssl);
    }

    @Override
    public boolean configurado() {
        return true;
    }

    @Override
    public Info info() {
        return info;
    }

    @Override
    public void enviar(String para, String asunto, String cuerpoPlano) {
        try {
            var mensaje = emisor.createMimeMessage();
            var helper = new MimeMessageHelper(mensaje, false, "UTF-8");
            if (desdeNombre != null && !desdeNombre.isBlank()) {
                helper.setFrom(desde, desdeNombre);
            } else {
                helper.setFrom(desde);
            }
            helper.setTo(para);
            helper.setSubject(asunto);
            helper.setText(cuerpoPlano, false);
            emisor.send(mensaje);
        } catch (Exception e) {
            throw new IllegalStateException("Fallo de envio SMTP: " + e.getMessage(), e);
        }
    }
}
