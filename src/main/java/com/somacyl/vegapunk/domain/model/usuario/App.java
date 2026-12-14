package com.somacyl.vegapunk.domain.model.usuario;

/**
 * Aplicaciones del ecosistema.
 *
 * FRANKY y ROBIN son las aplicaciones de negocio. EGGHEAD es la plataforma de
 * administracion (consola de gestion); sus usuarios no pertenecen a ninguna
 * aplicacion de negocio y solo pueden usar las operaciones administrativas
 * expresamente autorizadas.
 */
public enum App {
    FRANKY,
    ROBIN,
    EGGHEAD
}
