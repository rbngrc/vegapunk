package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthTokenJpaRepository extends JpaRepository<AuthTokenDbo, Long> {
    Optional<AuthTokenDbo> findByTokenAndRevocadoFalse(String token);
    void deleteByExpiraEnBefore(LocalDateTime cutoff);
}
