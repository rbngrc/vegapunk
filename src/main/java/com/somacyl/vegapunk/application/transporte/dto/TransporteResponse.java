package com.somacyl.vegapunk.application.transporte.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class TransporteResponse {

    private Long id;
    private String parcelaId;
    private String parcelaNombre;
    private String camionMatricula;
    private String camionMarca;
    private String camioneroDni;
    private String camioneroNombre;
    private LocalDate fechaCarga;
    private Double toneladasCargadas;
    private String tipoMadera;
    private String destino;
    private Long centroId;
    private String centroNombre;
    private boolean eudrCumplimiento;
    private boolean eudrGeolocalizacionOk;
    private boolean eudrReferenciaCatastralOk;
    private String parcelaReferenciaCatastral;
    private String parcelaWktGeolocalizacion;
    private String codigoTrazabilidad;
    private List<String> razonesIncumplimiento;
}
