package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "personal_asignado")
@Getter
@Setter
@NoArgsConstructor
public class PersonalAsignadoDbo {

    @Id
    private UUID id;

    @Column(name = "parcela_id", nullable = false)
    private UUID parcelaId;

    @Column(nullable = false)
    private String nombre;

    private String rol;

    private Double jornadas;

    @Column(name = "coste_jornada")
    private Double costeJornada;

    @Column(nullable = false)
    private LocalDate fecha;
}
