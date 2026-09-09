package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignada;
import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignadaId;
import com.somacyl.vegapunk.domain.port.out.MaquinariaAsignadaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.MaquinariaAsignadaJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.MaquinariaAsignadaMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class MaquinariaAsignadaRepositoryAdapter implements MaquinariaAsignadaRepository {

    private final MaquinariaAsignadaJpaRepository jpaRepository;
    private final MaquinariaAsignadaMapper mapper;

    @Override
    public void guardar(MaquinariaAsignada maquinaria) {
        jpaRepository.save(mapper.toDbo(maquinaria));
    }

    @Override
    public Optional<MaquinariaAsignada> buscarPorId(MaquinariaAsignadaId id) {
        return jpaRepository.findById(id.getValue()).map(mapper::toDomain);
    }

    @Override
    public List<MaquinariaAsignada> buscarPorParcelaId(String parcelaId) {
        return jpaRepository.findByParcelaId(UUID.fromString(parcelaId))
                .stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public void eliminarPorId(MaquinariaAsignadaId id) {
        jpaRepository.deleteById(id.getValue());
    }
}
