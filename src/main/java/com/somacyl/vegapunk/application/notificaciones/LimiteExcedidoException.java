package com.somacyl.vegapunk.application.notificaciones;

/** Limite de solicitudes por minuto de la aplicacion alcanzado (429). */
public class LimiteExcedidoException extends RuntimeException {

    public LimiteExcedidoException(String mensaje) {
        super(mensaje);
    }
}
