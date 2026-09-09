package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.transporte.TransporteApplicationService;
import com.somacyl.vegapunk.application.transporte.dto.TransporteRequest;
import com.somacyl.vegapunk.application.transporte.dto.TransporteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transportes")
@RequiredArgsConstructor
public class TransporteController {

    private final TransporteApplicationService transporteService;

    @PostMapping
    public ResponseEntity<TransporteResponse> registrarTransporte(@Valid @RequestBody TransporteRequest request) {
        TransporteResponse response = transporteService.registrarTransporte(request);
        return ResponseEntity.created(URI.create("/api/v1/transportes/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<TransporteResponse>> obtenerTodosLosTransportes() {
        List<TransporteResponse> transportes = transporteService.obtenerTodosLosTransportes();
        return ResponseEntity.ok(transportes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransporteResponse> obtenerTransportePorId(@PathVariable Long id) {
        return transporteService.obtenerTransportePorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/recalcular-eudr/{parcelaId}")
    public ResponseEntity<Void> recalcularEudr(@PathVariable String parcelaId) {
        transporteService.recalcularCumplimientoEudrParaParcela(parcelaId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransporteResponse> actualizarTransporte(
            @PathVariable Long id,
            @Valid @RequestBody TransporteRequest request) {
        return transporteService.actualizarTransporte(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarTransporte(@PathVariable Long id) {
        transporteService.eliminarTransporte(id);
        return ResponseEntity.noContent().build();
    }
}
