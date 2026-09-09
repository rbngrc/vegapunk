package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "transportes")
@Getter
@Setter
@NoArgsConstructor
public class TransporteDbo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parcela_id", nullable = false)
    private UUID parcelaId;

    @Column(name = "camion_matricula", nullable = false)
    private String camionMatricula;

    @Column(name = "camionero_dni", nullable = false)
    private String camioneroDni;

    @Column(name = "fecha_carga", nullable = false)
    private LocalDate fechaCarga;

    @Column(name = "toneladas_cargadas")
    private Double toneladasCargadas;

    @Column(name = "tipo_madera")
    private String tipoMadera;

    private String destino;

    @Column(name = "centro_id")
    private Long centroId;

    @Column(name = "eudr_cumplimiento")
    private Boolean eudrCumplimiento = false;

    @Column(name = "codigo_trazabilidad", nullable = false, unique = true)
    private String codigoTrazabilidad;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;
}
