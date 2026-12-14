package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.admin.EstadoEcosistemaService;
import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Estado del ecosistema para el dashboard.
 *
 * <p>La comprobacion es real (proceso + base de datos), no se infiere de un
 * 401. Solo la plataforma puede consultarla: el servicio lo exige además de la
 * sesion que ya pide {@link RequiereSesion}.</p>
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiereSesion
public class EstadoEcosistemaController {

    private final EstadoEcosistemaService service;

    public EstadoEcosistemaController(EstadoEcosistemaService service) {
        this.service = service;
    }

    @GetMapping("/status")
    public ResponseEntity<EstadoEcosistema> status() {
        return ResponseEntity.ok(service.estado(SesionContext.obligatoria()));
    }
}
