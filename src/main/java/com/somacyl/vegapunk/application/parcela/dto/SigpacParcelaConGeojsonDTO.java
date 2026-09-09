package com.somacyl.vegapunk.application.parcela.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SigpacParcelaConGeojsonDTO {
    private List<SigpacParcelaDTO> parcelas;
    private String geojson;
}
