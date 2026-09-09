package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.locationtech.jts.geom.Geometry;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "parcelas")
@Getter
@Setter
@NoArgsConstructor
public class ParcelaDbo {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nombre;

    @Column(columnDefinition = "geometry(Geometry,4326)")
    private Geometry geolocalizacion;

    // --- CAMPOS NUEVOS AÑADIDOS ---
    @Column(name = "referencia_catastral", unique = true)
    private String referenciaCatastral;

    @Column(name = "area_metros_cuadrados", columnDefinition = "NUMERIC(12, 2)")
    private Double areaMetrosCuadrados;

    @Column(name = "municipio", length = 150)
    private String municipio;

    @Column(name = "provincia", length = 100)
    private String provincia;

    @Column(name = "deforestacion_ok")
    private Boolean deforestacionOk;

    @Column(name = "produccion_legal_ok")
    private Boolean produccionLegalOk;

    @Column(name = "certificacion_pefc")
    private Boolean certificacionPefc;

    @Column(name = "codigo_certificacion_pefc", length = 100)
    private String codigoCertificacionPefc;

    @Column(name = "fecha_auditoria_pefc")
    private LocalDate fechaAuditoriaPefc;

    @Column(name = "fecha_vencimiento_pefc")
    private LocalDate fechaVencimientoPefc;

    @Column(name = "certificacion_sure")
    private Boolean certificacionSure;

    @Column(name = "codigo_certificacion_sure", length = 100)
    private String codigoCertificacionSure;

    @Column(name = "fecha_auditoria_sure")
    private LocalDate fechaAuditoriaSure;

    @Column(name = "fecha_vencimiento_sure")
    private LocalDate fechaVencimientoSure;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion", nullable = false)
    private OffsetDateTime fechaActualizacion;
}