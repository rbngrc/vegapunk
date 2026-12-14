package com.somacyl.vegapunk.application.usuario.dto;

/** Permiso efectivo de un usuario, tal como lo calcula Vegapunk. */
public record PermisoEfectivoResponse(String codigo, String app, String alcance, String origen) {
}
