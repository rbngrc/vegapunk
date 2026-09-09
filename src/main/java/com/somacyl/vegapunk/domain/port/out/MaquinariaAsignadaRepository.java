package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignada;
import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignadaId;

import java.util.List;
import java.util.Optional;

public interface MaquinariaAsignadaRepository {

    void guardar(MaquinariaAsignada maquinaria);

    Optional<MaquinariaAsignada> buscarPorId(MaquinariaAsignadaId id);

    List<MaquinariaAsignada> buscarPorParcelaId(String parcelaId);

    void eliminarPorId(MaquinariaAsignadaId id);
}
