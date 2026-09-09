package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.personal.PersonalAsignadoApplicationService;
import com.somacyl.vegapunk.application.personal.dto.PersonalAsignadoRequest;
import com.somacyl.vegapunk.application.personal.dto.PersonalAsignadoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/personal")
@RequiredArgsConstructor
public class PersonalAsignadoController {

    private final PersonalAsignadoApplicationService service;

    @PostMapping
    public ResponseEntity<PersonalAsignadoResponse> crear(@Valid @RequestBody PersonalAsignadoRequest request) {
        PersonalAsignadoResponse response = service.crear(request);
        return ResponseEntity.created(URI.create("/api/v1/personal/" + response.getId())).body(response);
    }

    @GetMapping
    public ResponseEntity<List<PersonalAsignadoResponse>> obtenerPorParcela(@RequestParam String parcelaId) {
        return ResponseEntity.ok(service.obtenerPorParcelaId(parcelaId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
