package com.somacyl.vegapunk.application.centro.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CentroRequest {

    @NotBlank(message = "El nombre es obligatorio.")
    private String nombre;

    private String direccion;

    @NotBlank(message = "El tipo es obligatorio.")
    private String tipo;

    private Double latitud;

    private Double longitud;
}
