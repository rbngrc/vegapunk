package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRolJpaRepository extends JpaRepository<UsuarioRolDbo, Long> {

    List<UsuarioRolDbo> findByUsuarioId(Long usuarioId);

    List<UsuarioRolDbo> findByRolId(Long rolId);

    Optional<UsuarioRolDbo> findByUsuarioIdAndRolId(Long usuarioId, Long rolId);

    boolean existsByUsuarioIdAndRolId(Long usuarioId, Long rolId);
}
