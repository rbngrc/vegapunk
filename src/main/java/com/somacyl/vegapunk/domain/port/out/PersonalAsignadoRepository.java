package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.personal.PersonalAsignado;
import com.somacyl.vegapunk.domain.model.personal.PersonalAsignadoId;

import java.util.List;
import java.util.Optional;

public interface PersonalAsignadoRepository {

    void guardar(PersonalAsignado personal);

    Optional<PersonalAsignado> buscarPorId(PersonalAsignadoId id);

    List<PersonalAsignado> buscarPorParcelaId(String parcelaId);

    void eliminarPorId(PersonalAsignadoId id);
}
