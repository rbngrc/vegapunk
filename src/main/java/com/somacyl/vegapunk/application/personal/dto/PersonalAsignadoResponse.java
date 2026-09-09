package com.somacyl.vegapunk.application.personal.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class PersonalAsignadoResponse {

    private String id;
    private String parcelaId;
    private String nombre;
    private String rol;
    private Double jornadas;
    private Double costeJornada;
    private LocalDate fecha;
}
