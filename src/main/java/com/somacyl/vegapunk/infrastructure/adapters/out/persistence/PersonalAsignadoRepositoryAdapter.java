package com.somacyl.vegapunk.infrastructure.adapters.out.persistence;

import com.somacyl.vegapunk.domain.model.personal.PersonalAsignado;
import com.somacyl.vegapunk.domain.model.personal.PersonalAsignadoId;
import com.somacyl.vegapunk.domain.port.out.PersonalAsignadoRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.PersonalAsignadoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.PersonalAsignadoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PersonalAsignadoRepositoryAdapter implements PersonalAsignadoRepository {

    private final PersonalAsignadoJpaRepository jpaRepository;
    private final PersonalAsignadoMapper mapper;

    @Override
    public void guardar(PersonalAsignado personal) {
        jpaRepository.save(mapper.toDbo(personal));
    }

    @Override
    public Optional<PersonalAsignado> buscarPorId(PersonalAsignadoId id) {
        return jpaRepository.findById(id.getValue()).map(mapper::toDomain);
    }

    @Override
    public List<PersonalAsignado> buscarPorParcelaId(String parcelaId) {
        return jpaRepository.findByParcelaId(UUID.fromString(parcelaId))
                .stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public void eliminarPorId(PersonalAsignadoId id) {
        jpaRepository.deleteById(id.getValue());
    }
}
