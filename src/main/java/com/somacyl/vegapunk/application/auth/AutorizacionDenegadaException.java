package com.somacyl.vegapunk.application.auth;

/**
 * Se lanza cuando la sesion no tiene privilegios para la operacion solicitada.
 * El {@code @ControllerAdvice} la traduce a HTTP 403.
 */
public class AutorizacionDenegadaException extends RuntimeException {

    public AutorizacionDenegadaException(String mensaje) {
        super(mensaje);
    }
}
