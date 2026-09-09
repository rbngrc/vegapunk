package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.parcela.Geolocalizacion;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import org.springframework.stereotype.Component;

@Component
public class ParcelaMapper {

    public ParcelaDbo toDbo(Parcela parcela) {
        if (parcela == null) {
            return null;
        }
        ParcelaDbo dbo = new ParcelaDbo();

        dbo.setId(parcela.getId().getValue());
        dbo.setNombre(parcela.getNombre());
        dbo.setReferenciaCatastral(parcela.getReferenciaCatastral());
        dbo.setAreaMetrosCuadrados(parcela.getAreaMetrosCuadrados());
        dbo.setMunicipio(parcela.getMunicipio());
        dbo.setProvincia(parcela.getProvincia());

        if (parcela.getGeolocalizacion() != null) {
            dbo.setGeolocalizacion(parcela.getGeolocalizacion().getGeometry());
        }

        dbo.setDeforestacionOk(parcela.getDeforestacionOk());
        dbo.setProduccionLegalOk(parcela.getProduccionLegalOk());
        dbo.setCertificacionPefc(parcela.getCertificacionPefc());
        dbo.setCodigoCertificacionPefc(parcela.getCodigoCertificacionPefc());
        dbo.setFechaAuditoriaPefc(parcela.getFechaAuditoriaPefc());
        dbo.setFechaVencimientoPefc(parcela.getFechaVencimientoPefc());
        dbo.setCertificacionSure(parcela.getCertificacionSure());
        dbo.setCodigoCertificacionSure(parcela.getCodigoCertificacionSure());
        dbo.setFechaAuditoriaSure(parcela.getFechaAuditoriaSure());
        dbo.setFechaVencimientoSure(parcela.getFechaVencimientoSure());

        return dbo;
    }

    public Parcela toDomain(ParcelaDbo dbo) {
        if (dbo == null) {
            return null;
        }

        Geolocalizacion geolocalizacion = null;
        if (dbo.getGeolocalizacion() != null) {
            geolocalizacion = new Geolocalizacion(dbo.getGeolocalizacion());
        }

        return Parcela.reconstruir(
                new ParcelaId(dbo.getId()),
                dbo.getNombre(),
                geolocalizacion,
                dbo.getReferenciaCatastral(),
                dbo.getAreaMetrosCuadrados(),
                dbo.getMunicipio(),
                dbo.getProvincia(),
                dbo.getDeforestacionOk(),
                dbo.getProduccionLegalOk(),
                dbo.getCertificacionPefc(),
                dbo.getCodigoCertificacionPefc(),
                dbo.getFechaAuditoriaPefc(),
                dbo.getFechaVencimientoPefc(),
                dbo.getCertificacionSure(),
                dbo.getCodigoCertificacionSure(),
                dbo.getFechaAuditoriaSure(),
                dbo.getFechaVencimientoSure()
        );
    }
}
