package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermisoDenegadoJpaRepository extends JpaRepository<PermisoDenegadoDbo, Long> {

    List<PermisoDenegadoDbo> findByUsuarioId(Long usuarioId);

    Optional<PermisoDenegadoDbo> findByUsuarioIdAndPermisoId(Long usuarioId, Long permisoId);
}
