package com.somacyl.vegapunk.application.camionero.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CamioneroRequest {

    @NotBlank(message = "El DNI es obligatorio.")
    private String dni;

    @NotBlank(message = "El nombre es obligatorio.")
    private String nombre;

    @NotBlank(message = "Los apellidos son obligatorios.")
    private String apellidos;

    private String telefono;

    private String email;

    private String numeroCarnet;
}
