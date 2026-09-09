package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.proveedor.ProveedorApplicationService;
import com.somacyl.vegapunk.application.proveedor.dto.ProveedorRequest;
import com.somacyl.vegapunk.application.proveedor.dto.ProveedorResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/proveedores")
@RequiredArgsConstructor
public class ProveedorController {

    private final ProveedorApplicationService proveedorService;

    @PostMapping
    public ResponseEntity<ProveedorResponse> registrarProveedor(@Valid @RequestBody ProveedorRequest request) {
        ProveedorResponse response = proveedorService.registrarProveedor(request);
        return ResponseEntity.created(URI.create("/api/v1/proveedores/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ProveedorResponse>> obtenerTodosLosProveedores() {
        List<ProveedorResponse> proveedores = proveedorService.obtenerTodosLosProveedores();
        return ResponseEntity.ok(proveedores);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProveedorResponse> obtenerProveedorPorId(@PathVariable Long id) {
        return proveedorService.obtenerProveedorPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProveedorResponse> actualizarProveedor(
            @PathVariable Long id,
            @Valid @RequestBody ProveedorRequest request) {
        return proveedorService.actualizarProveedor(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProveedor(@PathVariable Long id) {
        proveedorService.eliminarProveedor(id);
        return ResponseEntity.noContent().build();
    }
}
