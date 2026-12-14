package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import com.somacyl.vegapunk.domain.model.usuario.App;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CredencialTecnicaJpaRepository extends JpaRepository<CredencialTecnicaDbo, Long> {

    Optional<CredencialTecnicaDbo> findByIdentificador(String identificador);

    List<CredencialTecnicaDbo> findByAppOrderByCreadoEnDesc(App app);

    boolean existsByIdentificador(String identificador);
}
