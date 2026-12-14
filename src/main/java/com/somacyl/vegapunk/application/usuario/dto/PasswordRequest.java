package com.somacyl.vegapunk.application.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Solicitud de cambio o restablecimiento de contrasena.
 * La contrasena viaja solo en claro en la peticion y nunca se devuelve.
 */
public class PasswordRequest {

    @NotBlank(message = "La contrasena es obligatoria")
    @Size(min = 8, max = 128, message = "La contrasena debe tener entre 8 y 128 caracteres")
    private String password;

    public PasswordRequest() {
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
