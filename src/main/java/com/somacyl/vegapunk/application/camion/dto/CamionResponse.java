package com.somacyl.vegapunk.application.camion.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CamionResponse {

    private String matricula;
    private String marca;
    private String modelo;
    private Double capacidadToneladas;
    private Double tara;
    private boolean activo;
}
