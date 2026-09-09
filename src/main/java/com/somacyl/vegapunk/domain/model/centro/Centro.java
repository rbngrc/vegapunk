package com.somacyl.vegapunk.domain.model.centro;

import lombok.Getter;

import java.util.Objects;

@Getter
public class Centro {

    private final Long id;
    private String nombre;
    private String direccion;
    private String tipo;
    private Double latitud;
    private Double longitud;
    private boolean activo;

    private Centro(Long id, String nombre, String direccion, String tipo,
                   Double latitud, Double longitud, boolean activo) {
        this.id = id;
        this.nombre = Objects.requireNonNull(nombre);
        this.direccion = direccion;
        this.tipo = Objects.requireNonNull(tipo);
        this.latitud = latitud;
        this.longitud = longitud;
        this.activo = activo;
    }

    public static Centro crearNuevo(String nombre, String direccion, String tipo,
                                    Double latitud, Double longitud) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException("El tipo es obligatorio.");
        }
        return new Centro(null, nombre, direccion, tipo, latitud, longitud, true);
    }

    public static Centro reconstruir(Long id, String nombre, String direccion, String tipo,
                                     Double latitud, Double longitud, boolean activo) {
        return new Centro(id, nombre, direccion, tipo, latitud, longitud, activo);
    }

    public void actualizarDatos(String nombre, String direccion, String tipo,
                                Double latitud, Double longitud) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException("El tipo es obligatorio.");
        }
        this.nombre = nombre;
        this.direccion = direccion;
        this.tipo = tipo;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public void desactivar() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Centro centro = (Centro) o;
        return Objects.equals(id, centro.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
