package com.somacyl.vegapunk.application.dto;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
public class ParcelaResponse {

    private UUID id;
    private String nombre;
    private String wktGeolocalizacion;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;
    private String referenciaCatastral;
    private Double areaMetrosCuadrados;
}