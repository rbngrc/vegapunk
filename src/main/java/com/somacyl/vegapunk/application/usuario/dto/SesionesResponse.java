package com.somacyl.vegapunk.application.usuario.dto;

import java.time.LocalDateTime;

/**
 * Estado de las sesiones de un usuario.
 *
 * Nunca expone el valor de los tokens: solo fechas y recuentos.
 */
public record SesionesResponse(Long usuarioId,
                               LocalDateTime ultimoAcceso,
                               int sesionesActivas,
                               LocalDateTime caducaLaUltima) {
}
