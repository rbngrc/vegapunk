package com.somacyl.vegapunk.application.parcela.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ActualizarParcelaRequest {

    @NotBlank(message = "El nuevo nombre no puede estar vacío.")
    private String nombre;

    private String referenciaCatastral;
    private String municipio;
    private String provincia;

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
