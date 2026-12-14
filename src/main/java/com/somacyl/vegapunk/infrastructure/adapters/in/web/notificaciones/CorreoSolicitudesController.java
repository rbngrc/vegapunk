package com.somacyl.vegapunk.infrastructure.adapters.in.web.notificaciones;

import com.somacyl.vegapunk.application.notificaciones.CorreoSolicitudesService;
import com.somacyl.vegapunk.application.notificaciones.CorreoSolicitudesService.SolicitudDto;
import com.somacyl.vegapunk.application.seguridad.CredencialInvalidaException;
import com.somacyl.vegapunk.infrastructure.security.CredencialTecnicaContext;
import com.somacyl.vegapunk.infrastructure.security.CredencialTecnicaFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Solicitudes de correo de las aplicaciones al servicio central (Fase 2).
 *
 * <p>Sin `@RequiereSesion`: la autenticacion es la credencial tecnica, fijada
 * por {@link CredencialTecnicaFilter} en {@link CredencialTecnicaContext}.
 * La app de origen sale de la credencial; cualquier `app`/`from` del body se
 * ignora (no forma parte del contrato).</p>
 */
@RestController
@RequestMapping("/api/v1/mail/solicitudes")
public class CorreoSolicitudesController {

    private final CorreoSolicitudesService solicitudes;

    public CorreoSolicitudesController(CorreoSolicitudesService solicitudes) {
        this.solicitudes = solicitudes;
    }

    public record SolicitudRequest(@NotBlank String plantillaCodigo,
                                   List<String> destinatarios,
                                   Map<String, String> variables) {
    }

    @PostMapping
    public ResponseEntity<SolicitudDto> crear(
            @RequestHeader(value = "Idempotency-Key", required = false) String claveIdempotencia,
            @Valid @RequestBody SolicitudRequest request) {
        var resultado = solicitudes.crear(credencial(), claveIdempotencia,
                request.plantillaCodigo(), request.destinatarios(), request.variables());
        HttpStatus status = resultado.creada() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(resultado.solicitud());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudDto> consultar(@PathVariable Long id) {
        return ResponseEntity.ok(solicitudes.consultar(credencial(), id));
    }

    private com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService.CredencialValidada credencial() {
        var credencial = CredencialTecnicaContext.actual();
        if (credencial == null) {
            // Sin X-Api-Key (o invalida, ya cortada por el filtro): 401 generico.
            throw new CredencialInvalidaException();
        }
        return credencial;
    }
}
