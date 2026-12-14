package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.seguridad.CatalogoPermisosService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalogo/permisos")
@RequiereSesion
public class CatalogoPermisosController {

    private final CatalogoPermisosService catalogo;

    public CatalogoPermisosController(CatalogoPermisosService catalogo) {
        this.catalogo = catalogo;
    }

    public record AltaRequest(@NotBlank String codigo, @NotBlank String recurso,
                              @NotBlank String accion, @NotBlank String nombre,
                              String descripcion, List<String> alcancesSoportados) {
    }

    public record EdicionRequest(String nombre, String descripcion, Boolean activo,
                                 List<String> alcancesSoportados) {
    }

    public record SyncRequest(@NotBlank String app, List<CatalogoPermisosService.PermisoSync> permisos) {
    }

    @GetMapping
    public ResponseEntity<List<CatalogoPermisosService.PermisoDto>> listar(
            @RequestParam(required = false) String app) {
        App destino = app == null || app.isBlank() ? null : App.valueOf(app.trim().toUpperCase());
        return ResponseEntity.ok(catalogo.listar(SesionContext.obligatoria(), destino));
    }

    @PostMapping
    public ResponseEntity<CatalogoPermisosService.PermisoDto> crear(
            @RequestParam String app, @Valid @RequestBody AltaRequest request) {
        var alta = new CatalogoPermisosService.PermisoAlta(request.codigo(), request.recurso(),
                request.accion(), request.nombre(), request.descripcion(), request.alcancesSoportados());
        return ResponseEntity.ok(catalogo.crear(SesionContext.obligatoria(),
                App.valueOf(app.trim().toUpperCase()), alta));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CatalogoPermisosService.PermisoDto> actualizar(
            @PathVariable Long id, @RequestBody EdicionRequest request) {
        return ResponseEntity.ok(catalogo.actualizar(SesionContext.obligatoria(), id,
                request.nombre(), request.descripcion(), request.activo(),
                request.alcancesSoportados()));
    }

    /**
     * Sincronizacion idempotente desde el backend de una aplicacion.
     * La sesion debe ser de esa misma aplicacion (o de plataforma).
     */
    @PostMapping("/sync")
    public ResponseEntity<Integer> sincronizar(@Valid @RequestBody SyncRequest request) {
        App app = App.valueOf(request.app().trim().toUpperCase());
        return ResponseEntity.ok(catalogo.sincronizar(SesionContext.obligatoria(), app, request.permisos()));
    }
}
