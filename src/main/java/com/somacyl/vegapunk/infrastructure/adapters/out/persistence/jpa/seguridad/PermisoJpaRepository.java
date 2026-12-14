package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import com.somacyl.vegapunk.domain.model.usuario.App;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermisoJpaRepository extends JpaRepository<PermisoDbo, Long> {

    List<PermisoDbo> findByAppAndActivoTrueOrderByCodigoAsc(App app);

    List<PermisoDbo> findByAppOrderByCodigoAsc(App app);

    Optional<PermisoDbo> findByAppAndCodigo(App app, String codigo);

    boolean existsByAppAndCodigo(App app, String codigo);
}
