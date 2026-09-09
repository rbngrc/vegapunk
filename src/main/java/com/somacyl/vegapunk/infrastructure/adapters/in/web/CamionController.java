package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.camion.CamionApplicationService;
import com.somacyl.vegapunk.application.camion.dto.CamionRequest;
import com.somacyl.vegapunk.application.camion.dto.CamionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/camiones")
@RequiredArgsConstructor
public class CamionController {

    private final CamionApplicationService camionService;

    @PostMapping
    public ResponseEntity<CamionResponse> registrarCamion(@Valid @RequestBody CamionRequest request) {
        CamionResponse response = camionService.registrarCamion(request);
        return ResponseEntity.created(URI.create("/api/v1/camiones/" + response.getMatricula()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<CamionResponse>> obtenerTodosLosCamiones() {
        List<CamionResponse> camiones = camionService.obtenerTodosLosCamiones();
        return ResponseEntity.ok(camiones);
    }

    @GetMapping("/{matricula}")
    public ResponseEntity<CamionResponse> obtenerCamionPorMatricula(@PathVariable String matricula) {
        return camionService.obtenerCamionPorMatricula(matricula)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{matricula}")
    public ResponseEntity<CamionResponse> actualizarCamion(
            @PathVariable String matricula,
            @Valid @RequestBody CamionRequest request) {
        return camionService.actualizarCamion(matricula, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
