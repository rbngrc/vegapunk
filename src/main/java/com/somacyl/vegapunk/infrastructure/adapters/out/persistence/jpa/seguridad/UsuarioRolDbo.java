package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Asignacion de un rol personalizado a un usuario. El rol heredado
 * (usuarios.rol) se conserva intacto; estas asignaciones son adicionales
 * y solo dentro de la aplicacion del usuario.
 */
@Entity
@Table(name = "usuario_roles", uniqueConstraints =
        @UniqueConstraint(name = "uq_usuario_rol", columnNames = {"usuario_id", "rol_id"}))
@Getter
@Setter
@NoArgsConstructor
public class UsuarioRolDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private RolDefinicionDbo rol;
}
