package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.seguridad.AccesosUsuarioService;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ficha de accesos de un usuario: roles asignados, denegaciones y permisos efectivos. */
@RestController
@RequestMapping("/api/v1/usuarios/{id}")
@RequiereSesion
public class AccesosUsuarioController {

    private final AccesosUsuarioService accesos;

    public AccesosUsuarioController(AccesosUsuarioService accesos) {
        this.accesos = accesos;
    }

    public record RolRequest(@NotNull Long rolId) {
    }

    public record DenegacionRequest(@NotNull Long permisoId) {
    }

    @GetMapping("/accesos")
    public ResponseEntity<AccesosUsuarioService.AccesosDto> ficha(@PathVariable Long id) {
        return ResponseEntity.ok(accesos.ficha(SesionContext.obligatoria(), id));
    }

    @PostMapping("/roles")
    public ResponseEntity<Void> asignarRol(@PathVariable Long id, @Valid @RequestBody RolRequest request) {
        accesos.asignarRol(SesionContext.obligatoria(), id, request.rolId());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/roles/{rolId}")
    public ResponseEntity<Void> retirarRol(@PathVariable Long id, @PathVariable Long rolId) {
        accesos.retirarRol(SesionContext.obligatoria(), id, rolId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/denegaciones")
    public ResponseEntity<Void> denegar(@PathVariable Long id,
                                         @Valid @RequestBody DenegacionRequest request) {
        accesos.denegarPermiso(SesionContext.obligatoria(), id, request.permisoId());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/denegaciones/{permisoId}")
    public ResponseEntity<Void> quitarDenegacion(@PathVariable Long id,
                                                  @PathVariable Long permisoId) {
        accesos.quitarDenegacion(SesionContext.obligatoria(), id, permisoId);
        return ResponseEntity.noContent().build();
    }
}
