package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignada;
import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignadaId;
import org.springframework.stereotype.Component;

import java.util.UUID;

import java.util.UUID;

@Component
public class MaquinariaAsignadaMapper {

    public MaquinariaAsignadaDbo toDbo(MaquinariaAsignada domain) {
        if (domain == null) return null;
        MaquinariaAsignadaDbo dbo = new MaquinariaAsignadaDbo();
        dbo.setId(domain.getId().getValue());
        dbo.setParcelaId(UUID.fromString(domain.getParcelaId()));
        dbo.setNombre(domain.getNombre());
        dbo.setTipo(domain.getTipo());
        dbo.setHoras(domain.getHoras());
        dbo.setCosteHora(domain.getCosteHora());
        dbo.setFecha(domain.getFecha());
        return dbo;
    }

    public MaquinariaAsignada toDomain(MaquinariaAsignadaDbo dbo) {
        if (dbo == null) return null;
        return MaquinariaAsignada.reconstruir(
                new MaquinariaAsignadaId(dbo.getId()),
                dbo.getParcelaId().toString(),
                dbo.getNombre(),
                dbo.getTipo(),
                dbo.getHoras(),
                dbo.getCosteHora(),
                dbo.getFecha()
        );
    }
}
