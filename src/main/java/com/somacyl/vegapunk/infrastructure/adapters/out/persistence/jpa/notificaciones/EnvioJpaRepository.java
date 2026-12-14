package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EnvioJpaRepository extends JpaRepository<EnvioDbo, Long> {

    Page<EnvioDbo> findByEstadoOrderByCreadoEnAsc(String estado, Pageable paginable);

    Page<EnvioDbo> findAllByOrderByCreadoEnDesc(Pageable paginable);

    List<EnvioDbo> findByEventoId(Long eventoId);

    List<EnvioDbo> findByEstadoInAndProximoIntentoEnLessThanEqualOrderByCreadoEnAsc(
            List<String> estados, LocalDateTime ahora);

    List<EnvioDbo> findByEstadoInOrderByCreadoEnAsc(List<String> estados);

    long countByDestinatarioId(Long destinatarioId);
}
