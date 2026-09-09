package com.somacyl.vegapunk.application.parcela.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
public class ParcelaResponse {

    private UUID id;
    private String nombre;
    private String wktGeolocalizacion;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;
    private String referenciaCatastral;
    private Double areaMetrosCuadrados;
    private String municipio;
    private String provincia;
    private boolean eudrCompliant;

    private Boolean deforestacionOk;
    private Boolean produccionLegalOk;
    private Boolean certificacionPefc;
    private String codigoCertificacionPefc;
    private LocalDate fechaAuditoriaPefc;
    private LocalDate fechaVencimientoPefc;
    private Boolean certificacionSure;
    private String codigoCertificacionSure;
    private LocalDate fechaAuditoriaSure;
    private LocalDate fechaVencimientoSure;
}
