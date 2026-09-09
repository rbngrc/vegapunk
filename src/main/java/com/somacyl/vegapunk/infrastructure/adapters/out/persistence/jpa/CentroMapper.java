package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.centro.Centro;
import org.springframework.stereotype.Component;

@Component
public class CentroMapper {

    public CentroDbo toDbo(Centro centro) {
        if (centro == null) return null;
        CentroDbo dbo = new CentroDbo();
        dbo.setId(centro.getId());
        dbo.setNombre(centro.getNombre());
        dbo.setDireccion(centro.getDireccion());
        dbo.setTipo(centro.getTipo());
        dbo.setLatitud(centro.getLatitud());
        dbo.setLongitud(centro.getLongitud());
        dbo.setActivo(centro.isActivo());
        return dbo;
    }

    public Centro toDomain(CentroDbo dbo) {
        if (dbo == null) return null;
        return Centro.reconstruir(
                dbo.getId(),
                dbo.getNombre(),
                dbo.getDireccion(),
                dbo.getTipo(),
                dbo.getLatitud(),
                dbo.getLongitud(),
                dbo.getActivo() != null && dbo.getActivo()
        );
    }
}
