package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DestinatarioJpaRepository extends JpaRepository<DestinatarioDbo, Long> {

    List<DestinatarioDbo> findByActivoTrue();

    Optional<DestinatarioDbo> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
