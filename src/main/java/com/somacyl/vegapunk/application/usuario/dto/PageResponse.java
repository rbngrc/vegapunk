package com.somacyl.vegapunk.application.usuario.dto;

import java.util.List;

/**
 * Respuesta paginada de los endpoints administrativos de listado.
 * El endpoint historico {@code GET /api/v1/usuarios} sigue devolviendo una
 * lista plana; la paginacion vive en {@code GET /api/v1/admin/usuarios}.
 */
public record PageResponse<T>(List<T> items, int page, int size, int total, int totalPages) {

    public static <T> PageResponse<T> de(List<T> items, int page, int size, int total) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) total / (double) size);
        return new PageResponse<>(items, page, size, total, totalPages);
    }
}
