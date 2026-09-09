package com.somacyl.vegapunk.domain.model.maquinaria;

import lombok.Getter;

import java.time.LocalDate;
import java.util.Objects;

@Getter
public class MaquinariaAsignada {

    private final MaquinariaAsignadaId id;
    private final String parcelaId;
    private String nombre;
    private String tipo;
    private Double horas;
    private Double costeHora;
    private LocalDate fecha;

    private MaquinariaAsignada(MaquinariaAsignadaId id, String parcelaId, String nombre, String tipo,
                               Double horas, Double costeHora, LocalDate fecha) {
        this.id = Objects.requireNonNull(id);
        this.parcelaId = Objects.requireNonNull(parcelaId);
        this.nombre = Objects.requireNonNull(nombre);
        this.tipo = tipo;
        this.horas = horas;
        this.costeHora = costeHora;
        this.fecha = Objects.requireNonNull(fecha);
    }

    public static MaquinariaAsignada crearNuevo(String parcelaId, String nombre, String tipo,
                                                 Double horas, Double costeHora, LocalDate fecha) {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre es obligatorio.");
        return new MaquinariaAsignada(MaquinariaAsignadaId.generate(), parcelaId, nombre, tipo, horas, costeHora, fecha);
    }

    public static MaquinariaAsignada reconstruir(MaquinariaAsignadaId id, String parcelaId, String nombre, String tipo,
                                                  Double horas, Double costeHora, LocalDate fecha) {
        return new MaquinariaAsignada(id, parcelaId, nombre, tipo, horas, costeHora, fecha);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MaquinariaAsignada that = (MaquinariaAsignada) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }
}
