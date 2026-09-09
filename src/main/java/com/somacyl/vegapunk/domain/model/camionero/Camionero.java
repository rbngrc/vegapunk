package com.somacyl.vegapunk.domain.model.camionero;

import lombok.Getter;

import java.util.Objects;

@Getter
public class Camionero {

    private final CamioneroDni dni;
    private String nombre;
    private String apellidos;
    private String telefono;
    private String email;
    private String numeroCarnet;
    private boolean activo;

    private Camionero(CamioneroDni dni, String nombre, String apellidos,
                      String telefono, String email, String numeroCarnet, boolean activo) {
        this.dni = Objects.requireNonNull(dni);
        this.nombre = Objects.requireNonNull(nombre);
        this.apellidos = Objects.requireNonNull(apellidos);
        this.telefono = telefono;
        this.email = email;
        this.numeroCarnet = numeroCarnet;
        this.activo = activo;
    }

    public static Camionero crearNuevo(String dni, String nombre, String apellidos,
                                       String telefono, String email, String numeroCarnet) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (apellidos == null || apellidos.isBlank()) {
            throw new IllegalArgumentException("Los apellidos son obligatorios.");
        }
        return new Camionero(new CamioneroDni(dni), nombre, apellidos,
                telefono, email, numeroCarnet, true);
    }

    public static Camionero reconstruir(CamioneroDni dni, String nombre, String apellidos,
                                        String telefono, String email, String numeroCarnet, boolean activo) {
        return new Camionero(dni, nombre, apellidos, telefono, email, numeroCarnet, activo);
    }

    public void desactivar() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    public void actualizarDatos(String nombre, String apellidos,
                                String telefono, String email, String numeroCarnet) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (apellidos == null || apellidos.isBlank()) {
            throw new IllegalArgumentException("Los apellidos son obligatorios.");
        }
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.telefono = telefono;
        this.email = email;
        this.numeroCarnet = numeroCarnet;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Camionero camionero = (Camionero) o;
        return Objects.equals(dni, camionero.dni);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dni);
    }
}
