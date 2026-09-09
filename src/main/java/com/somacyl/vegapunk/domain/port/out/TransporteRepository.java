package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.transporte.Transporte;

import java.util.List;
import java.util.Optional;

public interface TransporteRepository {

    void guardar(Transporte transporte);

    Optional<Transporte> buscarPorId(Long id);

    List<Transporte> buscarTodas();

    List<Transporte> buscarPorParcelaId(String parcelaId);

    void eliminarPorId(Long id);
}
