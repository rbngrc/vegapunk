package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.maquinaria.MaquinariaAsignadaApplicationService;
import com.somacyl.vegapunk.application.maquinaria.dto.MaquinariaAsignadaRequest;
import com.somacyl.vegapunk.application.maquinaria.dto.MaquinariaAsignadaResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/maquinaria")
@RequiredArgsConstructor
public class MaquinariaAsignadaController {

    private final MaquinariaAsignadaApplicationService service;

    @PostMapping
    public ResponseEntity<MaquinariaAsignadaResponse> crear(@Valid @RequestBody MaquinariaAsignadaRequest request) {
        MaquinariaAsignadaResponse response = service.crear(request);
        return ResponseEntity.created(URI.create("/api/v1/maquinaria/" + response.getId())).body(response);
    }

    @GetMapping
    public ResponseEntity<List<MaquinariaAsignadaResponse>> obtenerPorParcela(@RequestParam String parcelaId) {
        return ResponseEntity.ok(service.obtenerPorParcelaId(parcelaId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
