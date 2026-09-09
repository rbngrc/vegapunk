package com.somacyl.vegapunk.application.transporte.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TransporteRequest {

    @NotBlank(message = "La parcela es obligatoria.")
    private String parcelaId;

    @NotBlank(message = "El camión es obligatorio.")
    private String camionMatricula;

    @NotBlank(message = "El camionero es obligatorio.")
    private String camioneroDni;

    @NotNull(message = "La fecha de carga es obligatoria.")
    private LocalDate fechaCarga;

    private Double toneladasCargadas;

    private String tipoMadera;

    private String destino;

    private Long centroId;

    private String parcelaReferenciaCatastral;
}
