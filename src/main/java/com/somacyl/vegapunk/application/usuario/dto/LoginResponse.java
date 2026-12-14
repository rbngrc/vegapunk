package com.somacyl.vegapunk.application.usuario.dto;

import java.util.List;

public class LoginResponse {
    private String username;
    private String rol;
    private String app;
    private String nombreCompleto;
    private String token;
    private String alcanceJson;
    /** Permisos efectivos calculados por Vegapunk (solo en /auth/me; aditivo). */
    private List<PermisoEfectivoResponse> permisos = List.of();

    public LoginResponse() {}
    public LoginResponse(String username, String rol, String app, String nombreCompleto, String token) {
        this.username = username;
        this.rol = rol;
        this.app = app;
        this.nombreCompleto = nombreCompleto;
        this.token = token;
    }

    public LoginResponse(String username, String rol, String app, String nombreCompleto, String token, String alcanceJson) {
        this(username, rol, app, nombreCompleto, token);
        this.alcanceJson = alcanceJson;
    }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getApp() { return app; }
    public void setApp(String app) { this.app = app; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getAlcanceJson() { return alcanceJson; }
    public void setAlcanceJson(String alcanceJson) { this.alcanceJson = alcanceJson; }
    public List<PermisoEfectivoResponse> getPermisos() { return permisos; }
    public void setPermisos(List<PermisoEfectivoResponse> permisos) {
        this.permisos = permisos == null ? List.of() : permisos;
    }
}
