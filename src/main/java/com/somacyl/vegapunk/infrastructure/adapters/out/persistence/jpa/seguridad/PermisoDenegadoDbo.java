package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Denegacion explicita de un permiso a un usuario: gana sobre cualquier rol. */
@Entity
@Table(name = "usuario_permisos_denegados", uniqueConstraints =
        @UniqueConstraint(name = "uq_usuario_permiso_denegado", columnNames = {"usuario_id", "permiso_id"}))
@Getter
@Setter
@NoArgsConstructor
public class PermisoDenegadoDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "permiso_id", nullable = false)
    private Long permisoId;
}
