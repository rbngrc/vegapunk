package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.seguridad.RolesDefinicionService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles/definiciones")
@RequiereSesion
public class RolesDefinicionController {

    private final RolesDefinicionService roles;

    public RolesDefinicionController(RolesDefinicionService roles) {
        this.roles = roles;
    }

    public record CrearRequest(@NotBlank String app, @NotBlank String codigo,
                               @NotBlank String nombre, String descripcion) {
    }

    public record EditarRequest(String nombre, String descripcion) {
    }

    public record DuplicarRequest(String codigo, String nombre) {
    }

    public record FijarPermisosRequest(List<RolesDefinicionService.RolPermisoDto> permisos) {
    }

    @GetMapping
    public ResponseEntity<List<RolesDefinicionService.RolDto>> listar(
            @RequestParam(required = false) String app) {
        App destino = app == null || app.isBlank() ? null : App.valueOf(app.trim().toUpperCase());
        return ResponseEntity.ok(roles.listar(SesionContext.obligatoria(), destino));
    }

    @PostMapping
    public ResponseEntity<RolesDefinicionService.RolDto> crear(@Valid @RequestBody CrearRequest request) {
        App app = App.valueOf(request.app().trim().toUpperCase());
        return ResponseEntity.ok(roles.crear(SesionContext.obligatoria(), app, request.codigo(),
                request.nombre(), request.descripcion()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RolesDefinicionService.RolDto> actualizar(
            @PathVariable Long id, @RequestBody EditarRequest request) {
        return ResponseEntity.ok(roles.actualizar(SesionContext.obligatoria(), id,
                request.nombre(), request.descripcion()));
    }

    @PatchMapping("/{id}/activo/{activo}")
    public ResponseEntity<RolesDefinicionService.RolDto> cambiarActivo(
            @PathVariable Long id, @PathVariable boolean activo) {
        return ResponseEntity.ok(roles.cambiarActivo(SesionContext.obligatoria(), id, activo));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        roles.eliminar(SesionContext.obligatoria(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/duplicar")
    public ResponseEntity<RolesDefinicionService.RolDto> duplicar(
            @PathVariable Long id, @RequestBody(required = false) DuplicarRequest request) {
        return ResponseEntity.ok(roles.duplicar(SesionContext.obligatoria(), id,
                request == null ? null : request.codigo(),
                request == null ? null : request.nombre()));
    }

    @GetMapping("/{id}/permisos")
    public ResponseEntity<List<RolesDefinicionService.RolPermisoDto>> permisos(@PathVariable Long id) {
        return ResponseEntity.ok(roles.permisosDe(SesionContext.obligatoria(), id));
    }

    @PutMapping("/{id}/permisos")
    public ResponseEntity<List<RolesDefinicionService.RolPermisoDto>> fijarPermisos(
            @PathVariable Long id, @RequestBody FijarPermisosRequest request) {
        return ResponseEntity.ok(roles.fijarPermisos(SesionContext.obligatoria(), id, request.permisos()));
    }

    @GetMapping("/{id}/usuarios")
    public ResponseEntity<List<RolesDefinicionService.UsuarioRolDto>> usuarios(@PathVariable Long id) {
        return ResponseEntity.ok(roles.usuariosDe(SesionContext.obligatoria(), id));
    }
}
