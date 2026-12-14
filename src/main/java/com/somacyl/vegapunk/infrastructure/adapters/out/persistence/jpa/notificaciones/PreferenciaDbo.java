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

/** Preferencia de un destinatario para una categoria de eventos. */
@Entity
@Table(name = "notif_preferencias", uniqueConstraints =
        @UniqueConstraint(name = "uq_notif_preferencia", columnNames = {"destinatario_id", "categoria"}))
@Getter
@Setter
@NoArgsConstructor
public class PreferenciaDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "destinatario_id", nullable = false)
    private Long destinatarioId;

    @Column(nullable = false, length = 40)
    private String categoria;

    @Column(name = "severidad_minima", nullable = false, length = 10)
    private String severidadMinima = "WARNING";

    @Column(nullable = false)
    private boolean activo = true;
}
