package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.centro.CentroApplicationService;
import com.somacyl.vegapunk.application.centro.dto.CentroRequest;
import com.somacyl.vegapunk.application.centro.dto.CentroResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/centros")
@RequiredArgsConstructor
public class CentroController {

    private final CentroApplicationService centroService;

    @PostMapping
    public ResponseEntity<CentroResponse> registrarCentro(@Valid @RequestBody CentroRequest request) {
        CentroResponse response = centroService.registrarCentro(request);
        return ResponseEntity.created(URI.create("/api/v1/centros/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<CentroResponse>> obtenerTodosLosCentros() {
        return ResponseEntity.ok(centroService.obtenerTodosLosCentros());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CentroResponse> obtenerCentroPorId(@PathVariable Long id) {
        return centroService.obtenerCentroPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}")
    public ResponseEntity<CentroResponse> actualizarCentro(
            @PathVariable Long id,
            @Valid @RequestBody CentroRequest request) {
        return centroService.actualizarCentro(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCentro(@PathVariable Long id) {
        boolean fueEliminada = centroService.eliminarCentro(id);
        return fueEliminada ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
