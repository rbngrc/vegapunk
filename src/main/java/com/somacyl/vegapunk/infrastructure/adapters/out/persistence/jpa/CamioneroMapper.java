package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.camionero.Camionero;
import com.somacyl.vegapunk.domain.model.camionero.CamioneroDni;
import org.springframework.stereotype.Component;

@Component
public class CamioneroMapper {

    public CamioneroDbo toDbo(Camionero camionero) {
        if (camionero == null) return null;
        CamioneroDbo dbo = new CamioneroDbo();
        dbo.setDni(camionero.getDni().getValue());
        dbo.setNombre(camionero.getNombre());
        dbo.setApellidos(camionero.getApellidos());
        dbo.setTelefono(camionero.getTelefono());
        dbo.setEmail(camionero.getEmail());
        dbo.setNumeroCarnet(camionero.getNumeroCarnet());
        dbo.setActivo(camionero.isActivo());
        return dbo;
    }

    public Camionero toDomain(CamioneroDbo dbo) {
        if (dbo == null) return null;
        return Camionero.reconstruir(
                new CamioneroDni(dbo.getDni()),
                dbo.getNombre(),
                dbo.getApellidos(),
                dbo.getTelefono(),
                dbo.getEmail(),
                dbo.getNumeroCarnet(),
                dbo.getActivo() != null && dbo.getActivo()
        );
    }
}
