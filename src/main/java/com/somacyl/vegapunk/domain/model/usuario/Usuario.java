package com.somacyl.vegapunk.domain.model.usuario;

import java.time.LocalDateTime;

public class Usuario {
    private Long id;
    private String username;
    private String email;
    private String passwordHash;
    private String nombre;
    private String apellidos;
    private Rol rol;
    private App app;
    private boolean activo;
    private String alcanceJson;
    private LocalDateTime fechaCreacion;

    public Usuario() {}

    private Usuario(Long id, String username, String email, String passwordHash,
                   String nombre, String apellidos, Rol rol, App app, boolean activo, String alcanceJson, LocalDateTime fechaCreacion) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.rol = rol;
        this.app = app;
        this.activo = activo;
        this.alcanceJson = alcanceJson;
        this.fechaCreacion = fechaCreacion;
    }

    public static Usuario crearNuevo(String username, String email, String passwordHash,
                                    String nombre, String apellidos, Rol rol, App app) {
        return new Usuario(null, username, email, passwordHash, nombre, apellidos, rol, app, true, null, null);
    }

    public static Usuario reconstruir(Long id, String username, String email, String passwordHash,
                                     String nombre, String apellidos, Rol rol, App app, boolean activo, String alcanceJson, LocalDateTime fechaCreacion) {
        return new Usuario(id, username, email, passwordHash, nombre, apellidos, rol, app, activo, alcanceJson, fechaCreacion);
    }

    public void activar() { this.activo = true; }
    public void desactivar() { this.activo = false; }
    public void cambiarPassword(String nuevoHash) { this.passwordHash = nuevoHash; }
    public void actualizarDatos(String nombre, String apellidos, String email, Rol rol) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email;
        this.rol = rol;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getNombre() { return nombre; }
    public String getApellidos() { return apellidos; }
    public Rol getRol() { return rol; }
    public App getApp() { return app; }
    public boolean isActivo() { return activo; }
    public String getAlcanceJson() { return alcanceJson; }
    public void setAlcanceJson(String alcanceJson) { this.alcanceJson = alcanceJson; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}
