package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AuthTokenJpaRepository extends JpaRepository<AuthTokenDbo, Long> {
    Optional<AuthTokenDbo> findByTokenAndRevocadoFalse(String token);
    List<AuthTokenDbo> findByUsuarioIdAndRevocadoFalse(Long usuarioId);

    /** Fecha del ultimo token emitido: se usa como ultimo acceso. */
    @Query("SELECT MAX(t.creadoEn) FROM AuthTokenDbo t WHERE t.usuarioId = :usuarioId")
    Optional<LocalDateTime> ultimoAccesoDe(@Param("usuarioId") Long usuarioId);

    /**
     * Revoca todas las sesiones abiertas de un usuario.
     *
     * <p>{@code flushAutomatically} es obligatorio: sin el, la limpieza de la
     * sesion ({@code clearAutomatically}) descartaria cambios pendientes en
     * otras tablas (por ejemplo la contrasena recien modificada) porque el
     * UPDATE en masa solo flusha su propia tabla.</p>
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE AuthTokenDbo t SET t.revocado = true "
            + "WHERE t.usuarioId = :usuarioId AND t.revocado = false")
    int revocarTodasDe(@Param("usuarioId") Long usuarioId);
}
