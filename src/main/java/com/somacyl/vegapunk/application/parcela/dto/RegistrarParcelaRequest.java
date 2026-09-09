package com.somacyl.vegapunk.application.parcela.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegistrarParcelaRequest {

    @NotBlank(message = "El nombre de la parcela no puede estar vacío.")
    private String nombre;

    // Recibimos la geometría como un string en formato WKT (Well-Known Text).
    // Por ejemplo: "POINT (30 10)", "POLYGON ((30 10, 40 40, 20 40, 10 20, 30 10))"
    // Hacemos que sea opcional por ahora, como en la BD.
    private String wktGeolocalizacion;
}