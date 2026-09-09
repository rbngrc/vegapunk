
package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.application.parcela.dto.SigpacParcelaDTO;
import java.util.List;

public interface WfsClient {
//    String getGeoJsonPorMunicipio(String provincia, String municipio);
    String getGeoJsonPorMunicipio(double x, double y);
}
