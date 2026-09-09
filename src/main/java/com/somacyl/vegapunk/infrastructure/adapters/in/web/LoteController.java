package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.lote.LoteApplicationService;
import com.somacyl.vegapunk.application.lote.dto.LoteRequest;
import com.somacyl.vegapunk.application.lote.dto.LoteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lotes")
@RequiredArgsConstructor
public class LoteController {

    private final LoteApplicationService loteService;

    @PostMapping
    public ResponseEntity<LoteResponse> crearLote(@Valid @RequestBody LoteRequest request) {
        LoteResponse response = loteService.crearLote(request);
        return ResponseEntity.created(URI.create("/api/v1/lotes/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<LoteResponse>> obtenerTodosLosLotes(
            @RequestParam(required = false) UUID parcelaId) {
        if (parcelaId != null) {
            return ResponseEntity.ok(loteService.obtenerLotesPorParcelaId(parcelaId));
        }
        return ResponseEntity.ok(loteService.obtenerTodosLosLotes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoteResponse> obtenerLotePorId(@PathVariable UUID id) {
        return loteService.obtenerLotePorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<LoteResponse> actualizarLote(
            @PathVariable UUID id,
            @Valid @RequestBody LoteRequest request) {
        return loteService.actualizarLote(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarLote(@PathVariable UUID id) {
        loteService.eliminarLote(id);
        return ResponseEntity.noContent().build();
    }
}
