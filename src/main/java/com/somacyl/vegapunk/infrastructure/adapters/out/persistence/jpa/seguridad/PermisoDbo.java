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

/** Permiso del catalogo de una aplicacion (recurso + accion). */
@Entity
@Table(name = "permisos_catalogo", uniqueConstraints =
        @UniqueConstraint(name = "uq_permiso_app_codigo", columnNames = {"app", "codigo"}))
@Getter
@Setter
@NoArgsConstructor
public class PermisoDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private App app;

    @Column(nullable = false, length = 120)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String recurso;

    @Column(nullable = false, length = 40)
    private String accion;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false)
    private boolean activo = true;

    /** Alcances que la aplicacion puede aplicar en este permiso, separados por comas. */
    @Column(name = "alcances_soportados", nullable = false, length = 200)
    private String alcancesSoportados = "GLOBAL";

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;
}
