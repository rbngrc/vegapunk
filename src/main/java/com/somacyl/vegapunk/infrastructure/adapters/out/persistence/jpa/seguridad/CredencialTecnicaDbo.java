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
 * Credencial tecnica de una aplicacion para el servicio central de correo.
 * Solo se guarda el hash del secreto; el secreto en claro se muestra una vez.
 */
@Entity
@Table(name = "credenciales_tecnicas", uniqueConstraints =
        @UniqueConstraint(name = "uq_credencial_identificador", columnNames = "identificador"))
@Getter
@Setter
@NoArgsConstructor
public class CredencialTecnicaDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private App app;

    /** Identificador publico de la credencial (no es secreto). */
    @Column(nullable = false, length = 80)
    private String identificador;

    /** Hash SHA-256 (Base64) del secreto. Nunca el secreto en claro. */
    @Column(name = "secreto_hash", nullable = false, length = 128)
    private String secretoHash;

    /** Ambitos tecnicos separados por comas, p. ej. CORREO_ENVIAR,CORREO_CONSULTAR. */
    @Column(nullable = false, length = 300)
    private String ambitos = "";

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "revocado_en")
    private LocalDateTime revocadoEn;

    @Column(name = "creado_por_usuario_id")
    private Long creadoPorUsuarioId;

    @Column(name = "creado_por_username", length = 80)
    private String creadoPorUsername;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "expira_en")
    private LocalDateTime expiraEn;

    @Column(name = "ultimo_uso_en")
    private LocalDateTime ultimoUsoEn;
}
