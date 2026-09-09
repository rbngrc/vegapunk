package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.lote.Lote;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoteRepository {

    void guardar(Lote lote);

    Optional<Lote> buscarPorId(UUID id);

    List<Lote> buscarPorParcelaId(UUID parcelaId);

    List<Lote> buscarTodas();

    void eliminarPorId(UUID id);
}
