package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaJpaRepository extends JpaRepository<AuditoriaDbo, Long> {

    Page<AuditoriaDbo> findByAppOrderByMomentoDesc(String app, Pageable paginable);

    Page<AuditoriaDbo> findAllByOrderByMomentoDesc(Pageable paginable);
}
