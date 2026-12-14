package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Solicitud de correo de una aplicacion al servicio central (Fase 2).
 * La app de origen procede siempre de la credencial tecnica validada.
 */
@Entity
@Table(name = "correo_solicitudes", uniqueConstraints =
        @UniqueConstraint(name = "uq_correo_solicitud_idempotencia",
                columnNames = {"origen_app", "clave_idempotencia"}))
@Getter
@Setter
@NoArgsConstructor
public class CorreoSolicitudDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "origen_app", nullable = false, length = 20)
    private String origenApp;

    @Column(name = "plantilla_codigo", nullable = false, length = 120)
    private String plantillaCodigo;

    @Column(name = "destinatarios_json", nullable = false, columnDefinition = "TEXT")
    private String destinatariosJson;

    @Column(name = "variables_json", nullable = false, columnDefinition = "TEXT")
    private String variablesJson = "{}";

    @Column(name = "clave_idempotencia", nullable = false, length = 120)
    private String claveIdempotencia;

    @Column(name = "contenido_hash", nullable = false, length = 128)
    private String contenidoHash;

    @Column(name = "evento_id")
    private Long eventoId;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;
}
