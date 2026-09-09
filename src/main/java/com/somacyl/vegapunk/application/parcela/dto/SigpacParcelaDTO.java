package com.somacyl.vegapunk.application.parcela.dto;

import lombok.Builder;
import lombok.Getter;
import org.locationtech.jts.geom.Geometry;

@Getter
@Builder
public class SigpacParcelaDTO {
    private final String parcela;
    private final String recinto;
    private final String regadio;
    private final Double area;
    private final Double perimetro;
    private final String usoSigpac;
    private final String geometria;
}
