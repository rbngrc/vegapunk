package com.somacyl.vegapunk.infrastructure.adapters.in.web.auth;

import com.somacyl.vegapunk.application.auth.AuthService;
import com.somacyl.vegapunk.application.seguridad.PermisosEfectivosService;
import com.somacyl.vegapunk.application.usuario.dto.LoginRequest;
import com.somacyl.vegapunk.application.usuario.dto.LoginResponse;
import com.somacyl.vegapunk.application.usuario.dto.PermisoEfectivoResponse;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Endpoints de autenticacion. Son publicos (no exigen sesion): el login
 * emite el token y {@code /me} y {@code /logout} validan o revocan el que se
 * envia. El CORS se configura de forma centralizada en {@code WebConfig}.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final PermisosEfectivosService permisosEfectivos;

    public AuthController(AuthService authService, PermisosEfectivosService permisosEfectivos) {
        this.authService = authService;
        this.permisosEfectivos = permisosEfectivos;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        return authService.login(request)
                .map(u -> ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").body(u))
                .orElseGet(() -> ResponseEntity.status(401).header(HttpHeaders.CACHE_CONTROL, "no-store").build());
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extraerToken(authHeader);
        return authService.usuarioPorToken(token)
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok()
                        .header(HttpHeaders.CACHE_CONTROL, "no-store")
                        .body(toResponse(u, token)))
                .orElseGet(() -> ResponseEntity.status(401)
                        .header(HttpHeaders.CACHE_CONTROL, "no-store")
                        .body(Map.of("mensaje", "No autenticado")));
    }

    /**
     * Permisos efectivos del titular del token. Los backends de Franky/Robin
     * deben comprobar aqui el permiso requerido (y el alcance devuelto)
     * antes de ejecutar operaciones de negocio, nunca fiarse del frontend.
     * Sin {@code codigo} devuelve la lista completa; con {@code codigo},
     * ademas {@code autorizado}. Sin token valido: 401.
     */
    public record PermisosResponse(String app, Boolean autorizado,
                                   java.util.List<PermisoEfectivoResponse> permisos) {
    }

    @GetMapping("/permisos")
    public ResponseEntity<?> permisos(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String app,
            @RequestParam(required = false) String codigo) {
        String token = extraerToken(authHeader);
        var usuario = authService.usuarioPorToken(token);
        if (usuario.isEmpty()) {
            return ResponseEntity.status(401)
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(Map.of("mensaje", "No autenticado"));
        }
        Usuario u = usuario.get();
        App destino = u.getApp();
        if (app != null && !app.isBlank()) {
            try {
                destino = App.valueOf(app.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body(Map.of("error", "Aplicacion desconocida: " + app));
            }
        }
        var efectivos = permisosEfectivos.efectivosDe(u, destino).stream()
                .map(p -> new PermisoEfectivoResponse(p.codigo(), p.app(), p.alcance(), p.origen()))
                .toList();
        Boolean autorizado = codigo == null || codigo.isBlank() ? null
                : efectivos.stream().anyMatch(p -> p.codigo().equalsIgnoreCase(codigo.trim()));
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new PermisosResponse(destino.name(), autorizado, efectivos));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        authService.logout(extraerToken(authHeader));
        return ResponseEntity.noContent().header(HttpHeaders.CACHE_CONTROL, "no-store").build();
    }

    private String extraerToken(String authHeader) {
        if (authHeader == null) return null;
        if (authHeader.startsWith("Bearer ")) return authHeader.substring(7).trim();
        return authHeader.trim();
    }

    private LoginResponse toResponse(Usuario u, String token) {
        String nombreCompleto = (u.getNombre() + " " + (u.getApellidos() == null ? "" : u.getApellidos())).trim();
        LoginResponse respuesta = new LoginResponse(u.getUsername(), u.getRol().name(), u.getApp().name(), nombreCompleto, token, u.getAlcanceJson());
        respuesta.setPermisos(permisosEfectivos.efectivosDe(u, u.getApp()).stream()
                .map(p -> new PermisoEfectivoResponse(p.codigo(), p.app(), p.alcance(), p.origen()))
                .toList());
        return respuesta;
    }
}
