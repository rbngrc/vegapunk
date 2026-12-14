package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EventoJpaRepository extends JpaRepository<EventoDbo, Long> {

    List<EventoDbo> findByDedupeClaveAndMomentoAfter(String dedupeClave, LocalDateTime desde);

    List<EventoDbo> findAllByOrderByMomentoDesc();
}
