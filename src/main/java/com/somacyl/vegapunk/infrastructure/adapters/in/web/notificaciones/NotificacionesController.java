package com.somacyl.vegapunk.infrastructure.adapters.in.web.notificaciones;

import com.somacyl.vegapunk.application.notificaciones.DestinatariosService;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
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

/**
 * Administracion de destinatarios, preferencias, historial y correo de
 * prueba. Todo exige sesion de plataforma salvo la confirmacion por token
 * que llega en el correo de verificacion.
 */
@RestController
@RequestMapping("/api/v1/notificaciones")
public class NotificacionesController {

    private final DestinatariosService destinatarios;

    public NotificacionesController(DestinatariosService destinatarios) {
        this.destinatarios = destinatarios;
    }

    public record CrearRequest(@NotBlank @Email String email, String nombre, Boolean esPrincipal) {
    }

    public record EditarRequest(String email, String nombre, Boolean activo, Boolean esPrincipal) {
    }

    public record PreferenciasRequest(List<DestinatariosService.PreferenciaDto> preferencias) {
    }

    public record VerificarRequest(@NotBlank String email, @NotBlank String token) {
    }

    public record PruebaRequest(@jakarta.validation.constraints.NotNull Long destinatarioId) {
    }

    @GetMapping("/destinatarios")
    @RequiereSesion
    public ResponseEntity<List<DestinatariosService.DestinatarioDto>> listar() {
        return ResponseEntity.ok(destinatarios.listar(SesionContext.obligatoria()));
    }

    @PostMapping("/destinatarios")
    @RequiereSesion
    public ResponseEntity<DestinatariosService.DestinatarioDto> crear(@Valid @RequestBody CrearRequest request) {
        return ResponseEntity.ok(destinatarios.crear(SesionContext.obligatoria(), request.email(),
                request.nombre(), request.esPrincipal()));
    }

    @PutMapping("/destinatarios/{id}")
    @RequiereSesion
    public ResponseEntity<DestinatariosService.DestinatarioDto> actualizar(
            @PathVariable Long id, @RequestBody EditarRequest request) {
        return ResponseEntity.ok(destinatarios.actualizar(SesionContext.obligatoria(), id,
                request.email(), request.nombre(), request.activo(), request.esPrincipal()));
    }

    @DeleteMapping("/destinatarios/{id}")
    @RequiereSesion
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        destinatarios.eliminar(SesionContext.obligatoria(), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/destinatarios/{id}/preferencias")
    @RequiereSesion
    public ResponseEntity<DestinatariosService.DestinatarioDto> preferencias(
            @PathVariable Long id, @RequestBody PreferenciasRequest request) {
        return ResponseEntity.ok(destinatarios.fijarPreferencias(SesionContext.obligatoria(), id,
                request.preferencias()));
    }

    @PatchMapping("/destinatarios/{id}/verificado")
    @RequiereSesion
    public ResponseEntity<DestinatariosService.DestinatarioDto> marcarVerificado(@PathVariable Long id) {
        return ResponseEntity.ok(destinatarios.marcarVerificado(SesionContext.obligatoria(), id));
    }

    /** Confirmacion con el token del correo. Publica a proposito: el token es el secreto. */
    @PostMapping("/verificar")
    public ResponseEntity<Void> verificar(@Valid @RequestBody VerificarRequest request) {
        destinatarios.verificarPorToken(request.email(), request.token());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/config")
    @RequiereSesion
    public ResponseEntity<DestinatariosService.ConfigDto> configuracion() {
        return ResponseEntity.ok(destinatarios.configuracion(SesionContext.obligatoria()));
    }

    @PostMapping("/prueba")
    @RequiereSesion
    public ResponseEntity<DestinatariosService.PruebaResultado> prueba(@Valid @RequestBody PruebaRequest request) {
        return ResponseEntity.ok(destinatarios.enviarPrueba(SesionContext.obligatoria(),
                request.destinatarioId()));
    }

    @GetMapping("/historial")
    @RequiereSesion
    public ResponseEntity<Page<DestinatariosService.HistorialDto>> historial(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String app,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String severidad,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(destinatarios.historial(SesionContext.obligatoria(),
                estado, app, categoria, severidad, page, size));
    }
}
