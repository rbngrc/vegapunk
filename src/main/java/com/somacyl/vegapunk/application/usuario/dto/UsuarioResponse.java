package com.somacyl.vegapunk.application.usuario.dto;

import java.time.LocalDateTime;

public class UsuarioResponse {
    private Long id;
    private String username;
    private String email;
    private String nombre;
    private String apellidos;
    private String rol;
    private String app;
    private boolean activo;
    private String alcanceJson;
    private LocalDateTime fechaCreacion;

    public UsuarioResponse() {}
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getApp() { return app; }
    public void setApp(String app) { this.app = app; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public String getAlcanceJson() { return alcanceJson; }
    public void setAlcanceJson(String alcanceJson) { this.alcanceJson = alcanceJson; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
