package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones;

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

import java.time.LocalDateTime;

/** Destinatario de notificaciones por correo. Nunca hardcodeado en codigo. */
@Entity
@Table(name = "notif_destinatarios", uniqueConstraints =
        @UniqueConstraint(name = "uq_notif_destinatario_email", columnNames = "email"))
@Getter
@Setter
@NoArgsConstructor
public class DestinatarioDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(length = 150)
    private String nombre;

    @Column(nullable = false)
    private boolean activo = true;

    /** Destinatario principal: recibe todo salvo que este desactivado. */
    @Column(name = "es_principal", nullable = false)
    private boolean esPrincipal = false;

    /** Hash SHA-256 del token de verificacion; nunca el token en claro. */
    @Column(name = "verificacion_token_hash", length = 128)
    private String verificacionTokenHash;

    @Column(name = "verificacion_expira_en")
    private LocalDateTime verificacionExpiraEn;

    @Column(name = "verificado_en")
    private LocalDateTime verificadoEn;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;
}
