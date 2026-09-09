package com.somacyl.vegapunk.application.lote.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
public class LoteResponse {

    private UUID id;
    private UUID parcelaId;
    private String nombre;
    private String especie;
    private Double superficieHectareas;
    private LocalDate fechaPlantacion;
}
