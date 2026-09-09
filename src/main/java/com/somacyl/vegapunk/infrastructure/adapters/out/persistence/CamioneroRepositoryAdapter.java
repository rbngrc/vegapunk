package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.camionero.Camionero;
import com.somacyl.vegapunk.domain.model.camionero.CamioneroDni;
import com.somacyl.vegapunk.domain.port.out.CamioneroRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.CamioneroJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.CamioneroMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CamioneroRepositoryAdapter implements CamioneroRepository {

    private final CamioneroJpaRepository jpaRepository;
    private final CamioneroMapper mapper;

    @Override
    public void guardar(Camionero camionero) {
        jpaRepository.save(mapper.toDbo(camionero));
    }

    @Override
    public Optional<Camionero> buscarPorDni(CamioneroDni dni) {
        return jpaRepository.findById(dni.getValue())
                .map(mapper::toDomain);
    }

    @Override
    public List<Camionero> buscarTodas() {
        return jpaRepository.findAll()
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminarPorDni(CamioneroDni dni) {
        jpaRepository.deleteById(dni.getValue());
    }
}
