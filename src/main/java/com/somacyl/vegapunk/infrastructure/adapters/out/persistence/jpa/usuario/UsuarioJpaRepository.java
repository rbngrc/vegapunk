package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.usuario;

import com.somacyl.vegapunk.domain.model.usuario.App;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioDbo, Long> {
    Optional<UsuarioDbo> findByUsername(String username);
    Optional<UsuarioDbo> findByEmail(String email);
    Optional<UsuarioDbo> findByUsernameAndApp(String username, App app);
    Optional<UsuarioDbo> findByEmailAndApp(String email, App app);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsernameAndApp(String username, App app);
    boolean existsByEmailAndApp(String email, App app);
}
