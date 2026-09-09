package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.centro.Centro;
import com.somacyl.vegapunk.domain.port.out.CentroRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.CentroJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.CentroMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CentroRepositoryAdapter implements CentroRepository {

    private final CentroJpaRepository jpaRepository;
    private final CentroMapper mapper;

    @Override
    public void guardar(Centro centro) {
        jpaRepository.save(mapper.toDbo(centro));
    }

    @Override
    public Optional<Centro> buscarPorId(Long id) {
        return jpaRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public List<Centro> buscarTodas() {
        return jpaRepository.findAll()
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminarPorId(Long id) {
        jpaRepository.deleteById(id);
    }
}
