package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.parcela.Geolocalizacion;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ParcelaRepository {

    void guardar(Parcela parcela);

    Optional<Parcela> buscarPorId(ParcelaId id);

    void eliminarPorId(ParcelaId id);

    Page<Parcela> buscarTodas(Pageable pageable);

    List<Parcela> buscarIntersectando(Geolocalizacion areaDeBusqueda);

    Optional<Parcela> buscarPorReferenciaCatastral(String referenciaCatastral);
}