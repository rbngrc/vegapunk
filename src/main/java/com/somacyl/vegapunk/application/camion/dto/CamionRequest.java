package com.somacyl.vegapunk.application.camion.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CamionRequest {

    @NotBlank(message = "La matrícula es obligatoria.")
    private String matricula;

    @NotBlank(message = "La marca es obligatoria.")
    private String marca;

    @NotBlank(message = "El modelo es obligatorio.")
    private String modelo;

    private Double capacidadToneladas;

    private Double tara;
}
