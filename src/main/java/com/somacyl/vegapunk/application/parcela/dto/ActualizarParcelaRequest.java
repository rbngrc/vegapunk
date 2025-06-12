package com.somacyl.vegapunk.application.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ActualizarParcelaRequest {

    @NotBlank(message = "El nuevo nombre no puede estar vacío.")
    private String nombre;

}