package com.somacyl.vegapunk.domain.model.personal;

import lombok.Getter;

import java.time.LocalDate;
import java.util.Objects;

@Getter
public class PersonalAsignado {

    private final PersonalAsignadoId id;
    private final String parcelaId;
    private String nombre;
    private String rol;
    private Double jornadas;
    private Double costeJornada;
    private LocalDate fecha;

    private PersonalAsignado(PersonalAsignadoId id, String parcelaId, String nombre, String rol,
                             Double jornadas, Double costeJornada, LocalDate fecha) {
        this.id = Objects.requireNonNull(id);
        this.parcelaId = Objects.requireNonNull(parcelaId);
        this.nombre = Objects.requireNonNull(nombre);
        this.rol = rol;
        this.jornadas = jornadas;
        this.costeJornada = costeJornada;
        this.fecha = Objects.requireNonNull(fecha);
    }

    public static PersonalAsignado crearNuevo(String parcelaId, String nombre, String rol,
                                               Double jornadas, Double costeJornada, LocalDate fecha) {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre es obligatorio.");
        return new PersonalAsignado(PersonalAsignadoId.generate(), parcelaId, nombre, rol, jornadas, costeJornada, fecha);
    }

    public static PersonalAsignado reconstruir(PersonalAsignadoId id, String parcelaId, String nombre, String rol,
                                                Double jornadas, Double costeJornada, LocalDate fecha) {
        return new PersonalAsignado(id, parcelaId, nombre, rol, jornadas, costeJornada, fecha);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PersonalAsignado that = (PersonalAsignado) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }
}
