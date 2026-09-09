package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.proveedor.Proveedor;
import com.somacyl.vegapunk.domain.port.out.ProveedorRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.ProveedorJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.ProveedorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ProveedorRepositoryAdapter implements ProveedorRepository {

    private final ProveedorJpaRepository jpaRepository;
    private final ProveedorMapper mapper;

    @Override
    public Proveedor guardar(Proveedor proveedor) {
        return mapper.toDomain(jpaRepository.save(mapper.toDbo(proveedor)));
    }

    @Override
    public Optional<Proveedor> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Proveedor> buscarTodas() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminarPorId(Long id) {
        jpaRepository.deleteById(id);
    }
}
