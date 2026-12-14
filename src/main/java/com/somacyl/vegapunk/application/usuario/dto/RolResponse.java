package com.somacyl.vegapunk.application.usuario.dto;

/**
 * Rol del catalogo junto a su alcance y el numero de cuentas que lo tienen.
 *
 * {@code etiqueta} es solo el nombre legible del enum: no se han inventado
 * roles ni descripciones nuevas.
 */
public record RolResponse(String rol,
                          String app,
                          String etiqueta,
                          boolean esPlataforma,
                          boolean administra,
                          int usuarios) {

    public static String etiquetaDe(String rol) {
        return rol == null ? null : rol.replace('_', ' ');
    }
}
