package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.camion.Camion;
import com.somacyl.vegapunk.domain.model.camion.CamionMatricula;
import com.somacyl.vegapunk.domain.port.out.CamionRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.CamionJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.CamionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CamionRepositoryAdapter implements CamionRepository {

    private final CamionJpaRepository jpaRepository;
    private final CamionMapper mapper;

    @Override
    public void guardar(Camion camion) {
        jpaRepository.save(mapper.toDbo(camion));
    }

    @Override
    public Optional<Camion> buscarPorMatricula(CamionMatricula matricula) {
        return jpaRepository.findById(matricula.getValue())
                .map(mapper::toDomain);
    }

    @Override
    public List<Camion> buscarTodas() {
        return jpaRepository.findAll()
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminarPorMatricula(CamionMatricula matricula) {
        jpaRepository.deleteById(matricula.getValue());
    }
}
