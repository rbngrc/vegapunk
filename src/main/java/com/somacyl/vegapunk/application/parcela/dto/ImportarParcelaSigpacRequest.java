package com.somacyl.vegapunk.application.parcela.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImportarParcelaSigpacRequest {
    private String parcela;
    private String recinto;
    private Double area;
    private String usoSigpac;
    private String geometria;
    private String referenciaCatastral;
    private String nombre;
}
