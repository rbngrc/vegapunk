package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.camionero.CamioneroApplicationService;
import com.somacyl.vegapunk.application.camionero.dto.CamioneroRequest;
import com.somacyl.vegapunk.application.camionero.dto.CamioneroResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/camioneros")
@RequiredArgsConstructor
public class CamioneroController {

    private final CamioneroApplicationService camioneroService;

    @PostMapping
    public ResponseEntity<CamioneroResponse> registrarCamionero(@Valid @RequestBody CamioneroRequest request) {
        CamioneroResponse response = camioneroService.registrarCamionero(request);
        return ResponseEntity.created(URI.create("/api/v1/camioneros/" + response.getDni()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<CamioneroResponse>> obtenerTodosLosCamioneros() {
        List<CamioneroResponse> camioneros = camioneroService.obtenerTodosLosCamioneros();
        return ResponseEntity.ok(camioneros);
    }

    @GetMapping("/{dni}")
    public ResponseEntity<CamioneroResponse> obtenerCamioneroPorDni(@PathVariable String dni) {
        return camioneroService.obtenerCamioneroPorDni(dni)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{dni}")
    public ResponseEntity<CamioneroResponse> actualizarCamionero(
            @PathVariable String dni,
            @Valid @RequestBody CamioneroRequest request) {
        return camioneroService.actualizarCamionero(dni, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
