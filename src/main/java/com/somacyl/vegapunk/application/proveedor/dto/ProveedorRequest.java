package com.somacyl.vegapunk.application.proveedor.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProveedorRequest {

    @NotBlank(message = "El nombre es obligatorio.")
    private String nombre;

    private String tipoDocumento = "NIF";

    @NotBlank(message = "El número de documento es obligatorio.")
    private String numeroDocumento;

    private String direccion;
    private String telefono;
    private String email;

    @NotBlank(message = "El país de origen es obligatorio.")
    private String paisOrigen;

    private String regionOrigen;
    private boolean activo = true;
}
