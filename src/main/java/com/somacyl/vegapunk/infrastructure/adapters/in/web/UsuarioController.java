package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.usuario.UsuarioApplicationService;
import com.somacyl.vegapunk.application.usuario.dto.Actualizacion;
import com.somacyl.vegapunk.application.usuario.dto.Creacion;
import com.somacyl.vegapunk.application.usuario.dto.PasswordRequest;
import com.somacyl.vegapunk.application.usuario.dto.SesionesResponse;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioRequest;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioResponse;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Gestion de usuarios.
 *
 * Requiere sesion ({@link RequiereSesion}, responde 401 sin ella). Quien puede
 * ver o modificar a cada usuario lo decide {@link UsuarioApplicationService}
 * a partir del rol y la app de la sesion: 403 si no alcanza ese usuario.
 *
 * El CORS se configura de forma centralizada en {@code WebConfig}.
 */
@RestController
@RequestMapping("/api/v1/usuarios")
@RequiereSesion
public class UsuarioController {
    private final UsuarioApplicationService service;

    public UsuarioController(UsuarioApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(
            @Validated(Creacion.class) @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(service.crear(SesionContext.obligatoria(), request));
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(service.listarVisibles(SesionContext.obligatoria()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarVisible(SesionContext.obligatoria(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizar(
            @PathVariable Long id,
            @Validated(Actualizacion.class) @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(service.actualizar(SesionContext.obligatoria(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(SesionContext.obligatoria(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activo/{activo}")
    public ResponseEntity<UsuarioResponse> cambiarEstado(
            @PathVariable Long id, @PathVariable boolean activo) {
        service.cambiarEstado(SesionContext.obligatoria(), id, activo);
        return ResponseEntity.ok(service.buscarVisible(SesionContext.obligatoria(), id));
    }

    /**
     * Cambia la contrasena y revoca todas las sesiones abiertas del usuario.
     * La clave nueva nunca se devuelve ni se registra.
     */
    @PostMapping("/{id}/password")
    public ResponseEntity<Void> restablecerPassword(
            @PathVariable Long id, @Valid @RequestBody PasswordRequest request) {
        service.restablecerPassword(SesionContext.obligatoria(), id, request.getPassword());
        return ResponseEntity.noContent().build();
    }

    /** Ultimo acceso y sesiones activas, sin exponer el valor de los tokens. */
    @GetMapping("/{id}/sesiones")
    public ResponseEntity<SesionesResponse> sesiones(@PathVariable Long id) {
        return ResponseEntity.ok(service.sesiones(SesionContext.obligatoria(), id));
    }
}
