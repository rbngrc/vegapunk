package com.somacyl.vegapunk.application.camionero.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CamioneroResponse {

    private String dni;
    private String nombre;
    private String apellidos;
    private String telefono;
    private String email;
    private String numeroCarnet;
    private boolean activo;
}
