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
 * Intento de envio de un evento a un destinatario (outbox).
 * Estados: PENDIENTE, ENVIADO, FALLIDO (reintentable), NO_CONFIGURADO.
 */
@Entity
@Table(name = "notif_envios", uniqueConstraints =
        @UniqueConstraint(name = "uq_notif_envio_evento_dest", columnNames = {"evento_id", "destinatario_id"}))
@Getter
@Setter
@NoArgsConstructor
public class EnvioDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @Column(name = "destinatario_id")
    private Long destinatarioId;

    /** Copia literal del destinatario en envios de solicitudes (sin fila en notif_destinatarios). */
    @Column(name = "destinatario_email", length = 254)
    private String destinatarioEmail;

    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(nullable = false)
    private int intentos = 0;

    @Column(name = "ultimo_error", length = 500)
    private String ultimoError;

    @Column(name = "proximo_intento_en")
    private LocalDateTime proximoIntentoEn;

    @Column(name = "enviado_en")
    private LocalDateTime enviadoEn;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;
}
