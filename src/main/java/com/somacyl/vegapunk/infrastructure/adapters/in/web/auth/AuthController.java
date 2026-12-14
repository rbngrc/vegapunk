package com.somacyl.vegapunk.infrastructure.adapters.in.web.auth;

import com.somacyl.vegapunk.application.auth.AuthService;
import com.somacyl.vegapunk.application.usuario.dto.LoginRequest;
import com.somacyl.vegapunk.application.usuario.dto.LoginResponse;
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

    public AuthController(AuthService authService) {
        this.authService = authService;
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
        return new LoginResponse(u.getUsername(), u.getRol().name(), u.getApp().name(), nombreCompleto, token, u.getAlcanceJson());
    }
}
