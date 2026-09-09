package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CamioneroJpaRepository extends JpaRepository<CamioneroDbo, String> {
}
