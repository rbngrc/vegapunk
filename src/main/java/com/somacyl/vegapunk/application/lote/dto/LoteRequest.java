package com.somacyl.vegapunk.application.lote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

@Data
public class LoteRequest {

    @NotNull(message = "La parcela es obligatoria.")
    private UUID parcelaId;

    @NotBlank(message = "El nombre del lote es obligatorio.")
    private String nombre;

    private String especie;

    private Double superficieHectareas;

    private LocalDate fechaPlantacion;
}
