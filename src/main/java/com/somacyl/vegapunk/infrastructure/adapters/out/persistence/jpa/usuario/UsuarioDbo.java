package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.usuario;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios", uniqueConstraints = {
        @UniqueConstraint(name = "uk_usuarios_username_app", columnNames = {"username", "app"}),
        @UniqueConstraint(name = "uk_usuarios_email_app", columnNames = {"email", "app"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioDbo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 128)
    private String passwordHash;

    @Column(name = "nombre", length = 100)
    private String nombre;

    @Column(name = "apellidos", length = 150)
    private String apellidos;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 50)
    private Rol rol;

    @Enumerated(EnumType.STRING)
    @Column(name = "app", nullable = false, length = 20)
    private App app;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @Column(name = "alcance_json", columnDefinition = "TEXT")
    private String alcanceJson;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;
}
