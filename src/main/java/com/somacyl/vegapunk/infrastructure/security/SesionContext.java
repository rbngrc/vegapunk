package com.somacyl.vegapunk.infrastructure.security;

import com.somacyl.vegapunk.application.auth.Sesion;

/**
 * Sesion del hilo de la peticion en curso.
 *
 * La fija {@link AuthTokenFilter} al inicio de cada peticion y la limpia al
 * terminar, de forma que nunca se filtra entre peticiones.
 */
public final class SesionContext {

    private static final ThreadLocal<Sesion> ACTUAL = new ThreadLocal<>();

    private SesionContext() {
    }

    public static void establecer(Sesion sesion) {
        ACTUAL.set(sesion);
    }

    public static Sesion actual() {
        return ACTUAL.get();
    }

    /**
     * @throws IllegalStateException si no hay sesion. Solo debe usarse en
     *     endpoints protegidos por {@link SesionInterceptor}, que garantiza
     *     que la sesion existe.
     */
    public static Sesion obligatoria() {
        Sesion sesion = ACTUAL.get();
        if (sesion == null) {
            throw new IllegalStateException("Se esperaba una sesion autenticada");
        }
        return sesion;
    }

    public static void limpiar() {
        ACTUAL.remove();
    }
}
