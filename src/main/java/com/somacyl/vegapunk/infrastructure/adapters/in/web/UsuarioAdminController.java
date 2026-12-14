package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.usuario.UsuarioApplicationService;
import com.somacyl.vegapunk.application.usuario.dto.FiltroUsuarios;
import com.somacyl.vegapunk.application.usuario.dto.PageResponse;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioResponse;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * Listado paginado de usuarios para la consola de Egghead.
 *
 * <p>{@code GET /api/v1/usuarios} sigue devolviendo la lista plana historica
 * para no romper contratos; la paginacion vive aqui, bajo un path nuevo. El
 * alcance lo impone la sesion: un administrador de aplicacion solo vera
 * usuarios de la suya aunque filtre por otra.</p>
 */
@RestController
@RequestMapping("/api/v1/admin/usuarios")
@RequiereSesion
public class UsuarioAdminController {

    private final UsuarioApplicationService service;

    public UsuarioAdminController(UsuarioApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<PageResponse<UsuarioResponse>> listar(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "app", required = false) String app,
            @RequestParam(name = "rol", required = false) String rol,
            @RequestParam(name = "activo", required = false) Boolean activo,
            @RequestParam(name = "q", required = false) String busqueda) {

        FiltroUsuarios filtro = new FiltroUsuarios(
                parseApp(app),
                parseRol(rol),
                activo,
                busqueda == null ? null : busqueda.trim());
        return ResponseEntity.ok(service.listarPaginado(SesionContext.obligatoria(), filtro, page, size));
    }

    private App parseApp(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return App.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Aplicacion desconocida: " + valor);
        }
    }

    private Rol parseRol(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return Rol.parse(valor);
    }
}
