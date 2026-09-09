package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.centro.Centro;

import java.util.List;
import java.util.Optional;

public interface CentroRepository {

    void guardar(Centro centro);

    Optional<Centro> buscarPorId(Long id);

    List<Centro> buscarTodas();

    void eliminarPorId(Long id);
}
