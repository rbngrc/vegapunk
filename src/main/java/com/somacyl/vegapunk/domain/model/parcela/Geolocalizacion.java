package com.somacyl.vegapunk.domain.model.parcela;

import lombok.NonNull;
import lombok.Value;
import org.locationtech.jts.geom.Geometry;

@Value
public class Geolocalizacion {

    @NonNull
    Geometry geometry;

}