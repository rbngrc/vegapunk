package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import com.somacyl.vegapunk.domain.model.usuario.App;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RolDefinicionJpaRepository extends JpaRepository<RolDefinicionDbo, Long> {

    List<RolDefinicionDbo> findByAppOrderByCodigoAsc(App app);

    Optional<RolDefinicionDbo> findByAppAndCodigo(App app, String codigo);

    boolean existsByAppAndCodigo(App app, String codigo);
}
