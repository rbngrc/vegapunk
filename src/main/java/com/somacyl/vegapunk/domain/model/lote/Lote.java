package com.somacyl.vegapunk.domain.model.lote;

import lombok.Getter;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Getter
public class Lote {

    private final UUID id;
    private final UUID parcelaId;
    private String nombre;
    private String especie;
    private Double superficieHectareas;
    private LocalDate fechaPlantacion;

    private Lote(UUID id, UUID parcelaId, String nombre, String especie, Double superficieHectareas, LocalDate fechaPlantacion) {
        this.id = Objects.requireNonNull(id);
        this.parcelaId = Objects.requireNonNull(parcelaId);
        this.nombre = Objects.requireNonNull(nombre);
        this.especie = especie;
        this.superficieHectareas = superficieHectareas;
        this.fechaPlantacion = fechaPlantacion;
    }

    public static Lote crearNuevo(UUID parcelaId, String nombre, String especie, Double superficieHectareas, LocalDate fechaPlantacion) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del lote es obligatorio.");
        }
        return new Lote(UUID.randomUUID(), parcelaId, nombre, especie, superficieHectareas, fechaPlantacion);
    }

    public static Lote reconstruir(UUID id, UUID parcelaId, String nombre, String especie, Double superficieHectareas, LocalDate fechaPlantacion) {
        return new Lote(id, parcelaId, nombre, especie, superficieHectareas, fechaPlantacion);
    }

    public void actualizarDatos(String nombre, String especie, Double superficieHectareas, LocalDate fechaPlantacion) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del lote es obligatorio.");
        }
        this.nombre = nombre;
        this.especie = especie;
        this.superficieHectareas = superficieHectareas;
        this.fechaPlantacion = fechaPlantacion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Lote lote = (Lote) o;
        return Objects.equals(id, lote.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
