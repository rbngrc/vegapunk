package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.transporte.Transporte;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TransporteMapper {

    public TransporteDbo toDbo(Transporte transporte) {
        if (transporte == null) return null;
        TransporteDbo dbo = new TransporteDbo();
        dbo.setId(transporte.getId());
        dbo.setParcelaId(UUID.fromString(transporte.getParcelaId()));
        dbo.setCamionMatricula(transporte.getCamionMatricula());
        dbo.setCamioneroDni(transporte.getCamioneroDni());
        dbo.setFechaCarga(transporte.getFechaCarga());
        dbo.setToneladasCargadas(transporte.getToneladasCargadas());
        dbo.setTipoMadera(transporte.getTipoMadera());
        dbo.setDestino(transporte.getDestino());
        dbo.setCentroId(transporte.getCentroId());
        dbo.setEudrCumplimiento(transporte.isEudrCumplimiento());
        dbo.setCodigoTrazabilidad(transporte.getCodigoTrazabilidad());
        return dbo;
    }

    public Transporte toDomain(TransporteDbo dbo) {
        if (dbo == null) return null;
        return Transporte.reconstruir(
                dbo.getId(),
                dbo.getParcelaId().toString(),
                dbo.getCamionMatricula(),
                dbo.getCamioneroDni(),
                dbo.getFechaCarga(),
                dbo.getToneladasCargadas(),
                dbo.getTipoMadera(),
                dbo.getDestino(),
                dbo.getCentroId(),
                dbo.getEudrCumplimiento() != null && dbo.getEudrCumplimiento(),
                dbo.getCodigoTrazabilidad()
        );
    }
}
