package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.personal.PersonalAsignado;
import com.somacyl.vegapunk.domain.model.personal.PersonalAsignadoId;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PersonalAsignadoMapper {

    public PersonalAsignadoDbo toDbo(PersonalAsignado domain) {
        if (domain == null) return null;
        PersonalAsignadoDbo dbo = new PersonalAsignadoDbo();
        dbo.setId(domain.getId().getValue());
        dbo.setParcelaId(UUID.fromString(domain.getParcelaId()));
        dbo.setNombre(domain.getNombre());
        dbo.setRol(domain.getRol());
        dbo.setJornadas(domain.getJornadas());
        dbo.setCosteJornada(domain.getCosteJornada());
        dbo.setFecha(domain.getFecha());
        return dbo;
    }

    public PersonalAsignado toDomain(PersonalAsignadoDbo dbo) {
        if (dbo == null) return null;
        return PersonalAsignado.reconstruir(
                new PersonalAsignadoId(dbo.getId()),
                dbo.getParcelaId().toString(),
                dbo.getNombre(),
                dbo.getRol(),
                dbo.getJornadas(),
                dbo.getCosteJornada(),
                dbo.getFecha()
        );
    }
}
