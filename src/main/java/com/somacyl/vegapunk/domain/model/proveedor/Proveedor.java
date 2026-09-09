package com.somacyl.vegapunk.domain.model.proveedor;

import lombok.Getter;

import java.util.Objects;

@Getter
public class Proveedor {

    private final Long id;
    private String nombre;
    private String tipoDocumento;
    private String numeroDocumento;
    private String direccion;
    private String telefono;
    private String email;
    private String paisOrigen;
    private String regionOrigen;
    private boolean activo;

    private Proveedor(Long id, String nombre, String tipoDocumento, String numeroDocumento,
                      String direccion, String telefono, String email,
                      String paisOrigen, String regionOrigen, boolean activo) {
        this.id = id;
        this.nombre = Objects.requireNonNull(nombre);
        this.tipoDocumento = Objects.requireNonNull(tipoDocumento);
        this.numeroDocumento = Objects.requireNonNull(numeroDocumento);
        this.direccion = direccion;
        this.telefono = telefono;
        this.email = email;
        this.paisOrigen = Objects.requireNonNull(paisOrigen);
        this.regionOrigen = regionOrigen;
        this.activo = activo;
    }

    public static Proveedor crearNuevo(String nombre, String tipoDocumento, String numeroDocumento,
                                       String direccion, String telefono, String email,
                                       String paisOrigen, String regionOrigen) {
        validarCamposObligatorios(nombre, numeroDocumento, paisOrigen);
        return new Proveedor(null, nombre, tipoDocumento, numeroDocumento,
                direccion, telefono, email, paisOrigen, regionOrigen, true);
    }

    public static Proveedor reconstruir(Long id, String nombre, String tipoDocumento, String numeroDocumento,
                                        String direccion, String telefono, String email,
                                        String paisOrigen, String regionOrigen, boolean activo) {
        return new Proveedor(id, nombre, tipoDocumento, numeroDocumento,
                direccion, telefono, email, paisOrigen, regionOrigen, activo);
    }

    public void actualizarDatos(String nombre, String tipoDocumento, String numeroDocumento,
                                String direccion, String telefono, String email,
                                String paisOrigen, String regionOrigen) {
        validarCamposObligatorios(nombre, numeroDocumento, paisOrigen);
        this.nombre = nombre;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.direccion = direccion;
        this.telefono = telefono;
        this.email = email;
        this.paisOrigen = paisOrigen;
        this.regionOrigen = regionOrigen;
    }

    public void desactivar() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    private static void validarCamposObligatorios(String nombre, String numeroDocumento, String paisOrigen) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (numeroDocumento == null || numeroDocumento.isBlank()) {
            throw new IllegalArgumentException("El número de documento es obligatorio.");
        }
        if (paisOrigen == null || paisOrigen.isBlank()) {
            throw new IllegalArgumentException("El país de origen es obligatorio.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Proveedor proveedor = (Proveedor) o;
        return Objects.equals(id, proveedor.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
