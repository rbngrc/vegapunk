package com.somacyl.vegapunk.application.usuario.dto;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;

/**
 * Filtros del listado administrativo. Un campo {@code null} no filtra.
 */
public record FiltroUsuarios(App app, Rol rol, Boolean activo, String busqueda) {

    /** Tamaño maximo de pagina admitido. */
    public static final int TAMANO_MAXIMO = 200;
}
