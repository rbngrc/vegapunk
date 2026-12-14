package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Administracion de credenciales tecnicas de aplicacion (solo plataforma;
 * lo impone el servicio). El secreto solo se devuelve al crear o rotar.
 */
@RestController
@RequestMapping("/api/v1/credenciales-tecnicas")
@RequiereSesion
public class CredencialesTecnicasController {

    private final CredencialesTecnicasService credenciales;

    public CredencialesTecnicasController(CredencialesTecnicasService credenciales) {
        this.credenciales = credenciales;
    }

    public record CrearRequest(@NotBlank String app, List<String> ambitos, String expiraEn) {
    }

    @GetMapping
    public ResponseEntity<List<CredencialesTecnicasService.CredencialDto>> listar(
            @RequestParam(required = false) String app) {
        App destino = app == null || app.isBlank() ? null : App.valueOf(app.trim().toUpperCase());
        return ResponseEntity.ok(credenciales.listar(SesionContext.obligatoria(), destino));
    }

    @PostMapping
    public ResponseEntity<CredencialesTecnicasService.CredencialCreadaDto> crear(
            @Valid @RequestBody CrearRequest request) {
        App app = App.valueOf(request.app().trim().toUpperCase());
        LocalDateTime expira = request.expiraEn() == null || request.expiraEn().isBlank()
                ? null : LocalDateTime.parse(request.expiraEn());
        return ResponseEntity.ok(credenciales.crear(SesionContext.obligatoria(), app,
                request.ambitos(), expira));
    }

    @PostMapping("/{id}/revocar")
    public ResponseEntity<CredencialesTecnicasService.CredencialDto> revocar(@PathVariable Long id) {
        return ResponseEntity.ok(credenciales.revocar(SesionContext.obligatoria(), id));
    }

    @PostMapping("/{id}/rotar")
    public ResponseEntity<CredencialesTecnicasService.CredencialCreadaDto> rotar(@PathVariable Long id) {
        return ResponseEntity.ok(credenciales.rotar(SesionContext.obligatoria(), id));
    }
}
