package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.parcela.Geolocalizacion;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import com.somacyl.vegapunk.domain.port.out.ParcelaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.ParcelaDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.ParcelaJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.ParcelaMapper;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ParcelaRepositoryAdapter implements ParcelaRepository {

    private final ParcelaJpaRepository jpaRepository;
    private final ParcelaMapper mapper;
    private final WKTWriter wktWriter = new WKTWriter();

    @Override
    public void guardar(Parcela parcela) {
        jpaRepository.save(mapper.toDbo(parcela));
    }

    @Override
    public Optional<Parcela> buscarPorId(ParcelaId id) {
        return jpaRepository.findById(id.getValue())
                .map(mapper::toDomain);
    }

    @Override
    public void eliminarPorId(ParcelaId id) {
        jpaRepository.deleteById(id.getValue());
    }

    @Override
    public Page<Parcela> buscarTodas(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public List<Parcela> buscarIntersectando(Geolocalizacion areaDeBusqueda) {
        if (areaDeBusqueda == null || areaDeBusqueda.getGeometry() == null) {
            return Collections.emptyList();
        }
        String wktString = wktWriter.write(areaDeBusqueda.getGeometry());
        List<ParcelaDbo> dbos = jpaRepository.buscarQueIntersectanNativo(wktString);
        return dbos.stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public Optional<Parcela> buscarPorReferenciaCatastral(String referenciaCatastral) {
        // Delegamos la búsqueda a la interfaz de Spring Data JPA.
        return jpaRepository.findByReferenciaCatastral(referenciaCatastral)
                .map(mapper::toDomain);
    }
}