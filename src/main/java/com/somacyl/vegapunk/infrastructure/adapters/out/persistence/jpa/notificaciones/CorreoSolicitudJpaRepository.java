package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface CorreoSolicitudJpaRepository extends JpaRepository<CorreoSolicitudDbo, Long> {

    Optional<CorreoSolicitudDbo> findByOrigenAppAndClaveIdempotencia(String origenApp, String claveIdempotencia);

    Optional<CorreoSolicitudDbo> findByIdAndOrigenApp(Long id, String origenApp);

    long countByOrigenAppAndCreadoEnAfter(String origenApp, LocalDateTime desde);
}
