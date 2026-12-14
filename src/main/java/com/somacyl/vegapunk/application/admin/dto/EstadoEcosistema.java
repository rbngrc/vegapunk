package com.somacyl.vegapunk.application.admin.dto;

import java.time.Instant;
import java.util.List;

/**
 * Estado del ecosistema para el dashboard de Egghead.
 *
 * Las comprobaciones son reales, no se infieren de un 401:
 * <ul>
 *   <li>{@code postgres}: consulta JDBC directa (version y esquemas).</li>
 *   <li>{@code aplicaciones[].estado}: DOWN si el proceso no responde por HTTP,
 *       UP si responde <strong>y</strong> la comprobacion de base de datos es
 *       positiva, DEGRADADO si responde pero la BD no se pudo verificar.</li>
 *   <li>{@code verificacionBaseDatos}: VERIFICADA / NO_VERIFICADA / ERROR.</li>
 * </ul>
 */
public record EstadoEcosistema(Instant comprobadoEn,
                               Postgres postgres,
                               List<Aplicacion> aplicaciones,
                               ResumenUsuarios usuarios,
                               List<Migracion> migraciones,
                               List<Error> ultimosErrores) {

    public record Postgres(String estado,
                           String version,
                           List<String> schemas,
                           long latenciaMs,
                           String ultimoError) {
    }

    public record Aplicacion(String id,
                             String nombre,
                             String url,
                             String estado,
                             String verificacionBaseDatos,
                             long latenciaMs,
                             long latenciaProcesoMs,
                             Instant comprobadoEn,
                             String ultimoError) {
    }

    public record Migracion(String app,
                            String estado,
                            String ultimaAplicada,
                            Integer aplicadas,
                            Integer fallos,
                            Integer pendientes,
                            String mensaje) {
    }

    public record ResumenUsuarios(int activos, int totales) {
    }

    public record Error(Instant momento, String origen, String mensaje) {
    }
}
