package com.somacyl.vegapunk.application.maquinaria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class MaquinariaAsignadaRequest {

    @NotBlank(message = "La parcela es obligatoria.")
    private String parcelaId;

    @NotBlank(message = "El nombre es obligatorio.")
    private String nombre;

    private String tipo;

    private Double horas;

    private Double costeHora;

    @NotNull(message = "La fecha es obligatoria.")
    private LocalDate fecha;
}
