package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface LoteJpaRepository extends JpaRepository<LoteDbo, UUID> {

    List<LoteDbo> findByParcelaIdOrderByNombreAsc(UUID parcelaId);
}
