package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import com.somacyl.vegapunk.domain.model.usuario.App;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Definicion de un rol de una aplicacion. Incluye los roles de sistema del
 * enum Rol (protegidos) y los personalizados creados desde Egghead.
 */
@Entity
@Table(name = "roles_definicion", uniqueConstraints =
        @UniqueConstraint(name = "uq_rol_app_codigo", columnNames = {"app", "codigo"}))
@Getter
@Setter
@NoArgsConstructor
public class RolDefinicionDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private App app;

    @Column(nullable = false, length = 80)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false)
    private boolean activo = true;

    /** Rol de sistema: no editable ni eliminable desde la consola. */
    @Column(nullable = false)
    private boolean sistema = false;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;
}
