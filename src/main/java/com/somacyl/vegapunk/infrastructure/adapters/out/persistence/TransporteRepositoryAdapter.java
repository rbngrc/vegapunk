package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.transporte.Transporte;
import com.somacyl.vegapunk.domain.port.out.TransporteRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.TransporteJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.TransporteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class TransporteRepositoryAdapter implements TransporteRepository {

    private final TransporteJpaRepository jpaRepository;
    private final TransporteMapper mapper;

    @Override
    public void guardar(Transporte transporte) {
        jpaRepository.save(mapper.toDbo(transporte));
    }

    @Override
    public Optional<Transporte> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Transporte> buscarTodas() {
        return jpaRepository.findAll()
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Transporte> buscarPorParcelaId(String parcelaId) {
        return jpaRepository.findByParcelaId(UUID.fromString(parcelaId))
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminarPorId(Long id) {
        jpaRepository.deleteById(id);
    }
}
