package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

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

/** Evento del ecosistema que puede generar una o varias notificaciones. */
@Entity
@Table(name = "notif_eventos")
@Getter
@Setter
@NoArgsConstructor
public class EventoDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime momento;

    @Column(nullable = false, length = 40)
    private String categoria;

    @Column(nullable = false, length = 80)
    private String tipo;

    @Column(nullable = false, length = 10)
    private String severidad;

    @Column(length = 20)
    private String app;

    @Column(nullable = false, length = 250)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(length = 120)
    private String actor;

    @Column(length = 250)
    private String afectado;

    @Column(name = "dedupe_clave", length = 250)
    private String dedupeClave;
}
