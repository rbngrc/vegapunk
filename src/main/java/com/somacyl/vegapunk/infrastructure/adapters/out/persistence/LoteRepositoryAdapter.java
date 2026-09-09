package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.lote.Lote;
import com.somacyl.vegapunk.domain.port.out.LoteRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.LoteJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.LoteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LoteRepositoryAdapter implements LoteRepository {

    private final LoteJpaRepository jpaRepository;
    private final LoteMapper mapper;

    @Override
    public void guardar(Lote lote) {
        jpaRepository.save(mapper.toDbo(lote));
    }

    @Override
    public Optional<Lote> buscarPorId(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Lote> buscarPorParcelaId(UUID parcelaId) {
        return jpaRepository.findByParcelaIdOrderByNombreAsc(parcelaId)
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Lote> buscarTodas() {
        return jpaRepository.findAll()
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminarPorId(UUID id) {
        jpaRepository.deleteById(id);
    }
}
