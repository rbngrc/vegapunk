package com.somacyl.vegapunk.application.centro.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CentroResponse {

    private Long id;
    private String nombre;
    private String direccion;
    private String tipo;
    private Double latitud;
    private Double longitud;
    private boolean activo;
}
