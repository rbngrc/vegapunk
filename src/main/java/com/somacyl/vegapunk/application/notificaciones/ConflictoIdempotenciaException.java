package com.somacyl.vegapunk.application.notificaciones;

/** La misma clave de idempotencia se reutilizo con contenido distinto (409). */
public class ConflictoIdempotenciaException extends RuntimeException {

    public ConflictoIdempotenciaException(String clave) {
        super("La clave de idempotencia " + clave + " ya se uso con otro contenido");
    }
}
