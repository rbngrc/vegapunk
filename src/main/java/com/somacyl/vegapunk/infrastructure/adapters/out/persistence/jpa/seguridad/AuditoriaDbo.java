package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Registro de auditoria de una operacion administrativa. Nunca guarda secretos. */
@Entity
@Table(name = "auditoria_eventos")
@Getter
@Setter
@NoArgsConstructor
public class AuditoriaDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime momento;

    @Column(name = "actor_usuario_id")
    private Long actorUsuarioId;

    @Column(name = "actor_username", length = 80)
    private String actorUsername;

    @Column(nullable = false, length = 80)
    private String accion;

    @Column(nullable = false, length = 60)
    private String entidad;

    @Column(name = "entidad_id", length = 80)
    private String entidadId;

    @Column(length = 20)
    private String app;

    @Column(columnDefinition = "TEXT")
    private String detalle;
}
