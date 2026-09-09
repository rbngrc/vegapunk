package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.camion.Camion;
import com.somacyl.vegapunk.domain.model.camion.CamionMatricula;
import org.springframework.stereotype.Component;

@Component
public class CamionMapper {

    public CamionDbo toDbo(Camion camion) {
        if (camion == null) return null;
        CamionDbo dbo = new CamionDbo();
        dbo.setMatricula(camion.getMatricula().getValue());
        dbo.setMarca(camion.getMarca());
        dbo.setModelo(camion.getModelo());
        dbo.setCapacidadToneladas(camion.getCapacidadToneladas());
        dbo.setTara(camion.getTara());
        dbo.setActivo(camion.isActivo());
        return dbo;
    }

    public Camion toDomain(CamionDbo dbo) {
        if (dbo == null) return null;
        return Camion.reconstruir(
                new CamionMatricula(dbo.getMatricula()),
                dbo.getMarca(),
                dbo.getModelo(),
                dbo.getCapacidadToneladas(),
                dbo.getTara(),
                dbo.getActivo() != null && dbo.getActivo()
        );
    }
}
