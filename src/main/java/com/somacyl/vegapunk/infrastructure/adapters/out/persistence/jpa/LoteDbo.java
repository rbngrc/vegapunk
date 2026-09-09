package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "lotes")
@Getter
@Setter
@NoArgsConstructor
public class LoteDbo {

    @Id
    private UUID id;

    @Column(name = "parcela_id", nullable = false)
    private UUID parcelaId;

    @Column(nullable = false)
    private String nombre;

    private String especie;

    @Column(name = "superficie_hectareas", columnDefinition = "NUMERIC(10, 2)")
    private Double superficieHectareas;

    @Column(name = "fecha_plantacion")
    private LocalDate fechaPlantacion;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion", nullable = false)
    private OffsetDateTime fechaActualizacion;
}
