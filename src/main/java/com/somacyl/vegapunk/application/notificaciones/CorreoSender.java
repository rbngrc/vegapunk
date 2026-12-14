package com.somacyl.vegapunk.application.notificaciones;

/**
 * Envio de correo del sistema de notificaciones.
 * Si SMTP no esta configurado, {@link #configurado()} es false y ningun
 * envio se intenta: la plataforma sigue funcionando sin correo.
 */
public interface CorreoSender {

    /** Estado visible (sin secretos) para la consola de administracion. */
    record Info(boolean configurado, String host, Integer puerto, String desde, boolean tls, boolean ssl) {
    }

    boolean configurado();

    Info info();

    /** @throws RuntimeException si el envio falla (SMTP caido, etc.) */
    void enviar(String para, String asunto, String cuerpoPlano);
}
