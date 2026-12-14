package com.somacyl.vegapunk.application.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Esquema de contrasenas usado por Vegapunk.
 *
 * <p>Se mantiene SHA-256 porque es el esquema que ya usan las cuentas
 * existentes y cambiarlo esta fuera del alcance de esta entrega (ver
 * SECURITY.md). Toda la generacion y comparacion pasa por aqui para no tener
 * variantes repartidas por el codigo.</p>
 */
public final class PasswordHasher {

    /** Politica minima compartida con la validacion de los DTO. */
    public static final int LONGITUD_MINIMA = 8;
    public static final int LONGITUD_MAXIMA = 128;

    private PasswordHasher() {
    }

    public static String hash(String password) {
        if (password == null) {
            throw new IllegalArgumentException("La contrasena es obligatoria");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    public static boolean coincide(String password, String hash) {
        if (password == null || hash == null) {
            return false;
        }
        return hash(password).equals(hash);
    }

    /** Valida la politica de longitud antes de guardar o cambiar una clave. */
    public static void exigirLongitudValida(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contrasena es obligatoria");
        }
        int longitud = password.length();
        if (longitud < LONGITUD_MINIMA || longitud > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException(
                    "La contrasena debe tener entre " + LONGITUD_MINIMA + " y "
                            + LONGITUD_MAXIMA + " caracteres");
        }
    }
}
