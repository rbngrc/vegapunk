package com.somacyl.vegapunk.application.parcela.mapper;

import com.somacyl.vegapunk.application.parcela.dto.ParcelaResponse;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;

public class ParcelaMapper {

    public static ParcelaResponse toResponse(Parcela parcela) {
        return ParcelaResponse.builder()
                .id(parcela.getId().getValue())
                .nombre(parcela.getNombre())
                .wktGeolocalizacion(
                        parcela.getGeolocalizacion() != null
                                ? parcela.getGeolocalizacion().getGeometry().toText()
                                : null)
                .referenciaCatastral(parcela.getReferenciaCatastral())
                .areaMetrosCuadrados(parcela.getAreaMetrosCuadrados())
                .build();
    }
}
