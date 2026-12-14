package com.somacyl.vegapunk.application.auth;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;

/**
 * Sesion autenticada que da acceso a las operaciones administrativas.
 *
 * La autorizacion se calcula siempre a partir de la combinacion rol + app:
 * un rol por si solo nunca habilita nada. {@code EGGHEAD_ADMIN} solo es
 * plataforma cuando ademas pertenece a {@code App.EGGHEAD}, y los
 * administradores de Franky o Robin solo alcanzan la app de la que son
 * administradores.
 */
public record Sesion(Long usuarioId, String username, Rol rol, App app, String alcanceJson) {

    /** Administrador de plataforma: acceso al ecosistema completo. */
    public boolean esPlataforma() {
        return app == App.EGGHEAD && rol.esPlataforma();
    }

    /** Administrador de la app indicada, comprobando rol y app a la vez. */
    public boolean esAdminDe(App destino) {
        return app == destino && rol.esAdminDe(destino);
    }

    /** Puede consultar o gestionar usuarios de la app indicada. */
    public boolean puedeGestionar(App destino) {
        return esPlataforma() || esAdminDe(destino);
    }

    /** Tiene algun privilegio de administracion sobre el ecosistema. */
    public boolean esAdminDeAlgunaApp() {
        return esPlataforma() || puedeGestionar(App.FRANKY) || puedeGestionar(App.ROBIN);
    }

    public String descripcion() {
        return username + " [" + rol + "/" + app + "]";
    }
}
