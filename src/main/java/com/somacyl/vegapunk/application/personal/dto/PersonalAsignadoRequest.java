package com.somacyl.vegapunk.application.personal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PersonalAsignadoRequest {

    @NotBlank(message = "La parcela es obligatoria.")
    private String parcelaId;

    @NotBlank(message = "El nombre es obligatorio.")
    private String nombre;

    private String rol;

    private Double jornadas;

    private Double costeJornada;

    @NotNull(message = "La fecha es obligatoria.")
    private LocalDate fecha;
}
