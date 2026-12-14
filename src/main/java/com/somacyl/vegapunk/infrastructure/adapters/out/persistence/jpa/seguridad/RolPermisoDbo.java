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

/** Permiso concedido a un rol, con su alcance de datos. */
@Entity
@Table(name = "rol_permisos", uniqueConstraints =
        @UniqueConstraint(name = "uq_rol_permiso", columnNames = {"rol_id", "permiso_id"}))
@Getter
@Setter
@NoArgsConstructor
public class RolPermisoDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private RolDefinicionDbo rol;

    @ManyToOne(optional = false)
    @JoinColumn(name = "permiso_id", nullable = false)
    private PermisoDbo permiso;

    @Column(nullable = false, length = 30)
    private String alcance = "GLOBAL";
}
