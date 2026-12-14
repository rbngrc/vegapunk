package com.somacyl.vegapunk.domain.model.usuario;

/**
 * Roles del ecosistema.
 *
 * No se han anadido roles de negocio: los valores de Franky y Robin son los que
 * ya existian. EGGHEAD_ADMIN es un rol de plataforma, no un rol de aplicacion
 * de negocio, y por eso se comprueba junto con la {@link App} del usuario.
 */
public enum Rol {
    // Plataforma (Egghead)
    EGGHEAD_ADMIN,
    // Franky
    ADMIN_GENERAL,
    ADMIN_CHOPOS,
    ADMIN_FORESTAL,
    EMPRESA,
    CAMIONERO,
    AGENTE_FORESTAL_OPERARIO,
    // Robin
    ROBIN_EMPRESA,
    ROBIN_CONTRATANTE,
    ROBIN_DIRECCION_OBRA,
    ROBIN_MASTER;

    /** El rol de plataforma solo es valido en la app EGGHEAD. */
    public boolean esPlataforma() {
        return this == EGGHEAD_ADMIN;
    }

    /** El rol que administra los usuarios de la app indicada. */
    public boolean esAdminDe(App app) {
        return switch (app) {
            case FRANKY -> this == ADMIN_GENERAL;
            case ROBIN -> this == ROBIN_MASTER;
            case EGGHEAD -> this == EGGHEAD_ADMIN;
        };
    }

    /** La app en la que este rol puede existir. */
    public App appPropia() {
        return switch (this) {
            case EGGHEAD_ADMIN -> App.EGGHEAD;
            case ROBIN_EMPRESA, ROBIN_CONTRATANTE, ROBIN_DIRECCION_OBRA, ROBIN_MASTER -> App.ROBIN;
            default -> App.FRANKY;
        };
    }

    /**
     * Convierte el texto de una peticion en un rol.
     *
     * @throws IllegalArgumentException si esta vacio o no es un valor del enum.
     */
    public static Rol parse(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El rol es obligatorio");
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Rol desconocido: " + valor);
        }
    }
}
