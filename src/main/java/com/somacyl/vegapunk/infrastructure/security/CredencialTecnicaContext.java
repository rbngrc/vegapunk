package com.somacyl.vegapunk.infrastructure.security;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService.CredencialValidada;

/**
 * Credencial tecnica validada de la peticion en curso (servicio-a-servicio).
 * Independiente de {@link SesionContext}: una credencial tecnica nunca crea
 * sesion de usuario, asi que no abre endpoints de administracion de usuarios.
 */
public final class CredencialTecnicaContext {

    private static final ThreadLocal<CredencialValidada> ACTUAL = new ThreadLocal<>();

    private CredencialTecnicaContext() {
    }

    public static void establecer(CredencialValidada credencial) {
        ACTUAL.set(credencial);
    }

    public static CredencialValidada actual() {
        return ACTUAL.get();
    }

    /** Exige una credencial tecnica autenticada con el ambito indicado (403). */
    public static CredencialValidada obligatoriaConAmbito(String ambito) {
        CredencialValidada credencial = ACTUAL.get();
        if (credencial == null) {
            throw new AutorizacionDenegadaException(
                    "Se requiere una credencial tecnica con el ambito " + ambito);
        }
        CredencialesTecnicasServiceAssertions.exigir(credencial, ambito);
        return credencial;
    }

    public static void limpiar() {
        ACTUAL.remove();
    }

    // Puente minimo para no acoplar el contexto a la logica del servicio.
    private static final class CredencialesTecnicasServiceAssertions {
        static void exigir(CredencialValidada credencial, String ambito) {
            if (!credencial.ambitos().contains(ambito)) {
                throw new AutorizacionDenegadaException("La credencial tecnica "
                        + credencial.identificador() + " no tiene el ambito " + ambito);
            }
        }
    }
}
