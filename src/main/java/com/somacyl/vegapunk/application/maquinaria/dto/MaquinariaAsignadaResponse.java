package com.somacyl.vegapunk.application.maquinaria.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class MaquinariaAsignadaResponse {

    private String id;
    private String parcelaId;
    private String nombre;
    private String tipo;
    private Double horas;
    private Double costeHora;
    private LocalDate fecha;
}
