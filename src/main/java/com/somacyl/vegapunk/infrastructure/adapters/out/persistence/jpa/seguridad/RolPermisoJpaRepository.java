package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RolPermisoJpaRepository extends JpaRepository<RolPermisoDbo, Long> {

    List<RolPermisoDbo> findByRolId(Long rolId);

    void deleteByRolId(Long rolId);

    long countByPermisoId(Long permisoId);
}
