package com.somacyl.vegapunk.application.proveedor.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProveedorResponse {
    private Long id;
    private String nombre;
    private String tipoDocumento;
    private String numeroDocumento;
    private String direccion;
    private String telefono;
    private String email;
    private String paisOrigen;
    private String regionOrigen;
    private boolean activo;
}
