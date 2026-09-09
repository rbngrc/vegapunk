package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.lote.Lote;
import org.springframework.stereotype.Component;

@Component
public class LoteMapper {

    public LoteDbo toDbo(Lote lote) {
        if (lote == null) return null;
        LoteDbo dbo = new LoteDbo();
        dbo.setId(lote.getId());
        dbo.setParcelaId(lote.getParcelaId());
        dbo.setNombre(lote.getNombre());
        dbo.setEspecie(lote.getEspecie());
        dbo.setSuperficieHectareas(lote.getSuperficieHectareas());
        dbo.setFechaPlantacion(lote.getFechaPlantacion());
        return dbo;
    }

    public Lote toDomain(LoteDbo dbo) {
        if (dbo == null) return null;
        return Lote.reconstruir(
                dbo.getId(),
                dbo.getParcelaId(),
                dbo.getNombre(),
                dbo.getEspecie(),
                dbo.getSuperficieHectareas(),
                dbo.getFechaPlantacion()
        );
    }
}
