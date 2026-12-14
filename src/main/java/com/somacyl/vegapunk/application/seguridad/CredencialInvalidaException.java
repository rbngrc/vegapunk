package com.somacyl.vegapunk.application.seguridad;

/** Credencial tecnica no valida (inexistente, revocada, caducada o secreto incorrecto). */
public class CredencialInvalidaException extends RuntimeException {

    public CredencialInvalidaException() {
        super("Credencial tecnica no valida");
    }
}
