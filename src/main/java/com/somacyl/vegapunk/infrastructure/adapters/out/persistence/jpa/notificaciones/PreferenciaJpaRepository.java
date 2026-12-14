package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PreferenciaJpaRepository extends JpaRepository<PreferenciaDbo, Long> {

    List<PreferenciaDbo> findByDestinatarioId(Long destinatarioId);

    Optional<PreferenciaDbo> findByDestinatarioIdAndCategoria(Long destinatarioId, String categoria);
}
