package com.somacyl.vegapunk.application.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UsuarioRequest {

    @NotBlank(groups = {Creacion.class, Actualizacion.class}, message = "El nombre de usuario es obligatorio")
    @Size(max = 50, message = "El nombre de usuario no puede superar 50 caracteres")
    private String username;

    @NotBlank(groups = {Creacion.class, Actualizacion.class}, message = "El email es obligatorio")
    @Email(groups = {Creacion.class, Actualizacion.class}, message = "El email no es valido")
    @Size(max = 150, message = "El email no puede superar 150 caracteres")
    private String email;

    /** Solo en alta: la contrasena nunca se actualiza desde este endpoint. */
    @NotBlank(groups = Creacion.class, message = "La contrasena es obligatoria")
    @Size(min = 8, max = 128, groups = Creacion.class,
            message = "La contrasena debe tener entre 8 y 128 caracteres")
    private String password;

    @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
    private String nombre;

    @Size(max = 150, message = "Los apellidos no pueden superar 150 caracteres")
    private String apellidos;

    @NotBlank(groups = {Creacion.class, Actualizacion.class}, message = "El rol es obligatorio")
    @Size(max = 50, message = "El rol no puede superar 50 caracteres")
    private String rol;

    /** Solo en alta: mover un usuario entre aplicaciones no esta permitido. */
    @Size(max = 20, message = "La aplicacion no puede superar 20 caracteres")
    private String app;

    public UsuarioRequest() {
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getApp() {
        return app;
    }

    public void setApp(String app) {
        this.app = app;
    }
}
