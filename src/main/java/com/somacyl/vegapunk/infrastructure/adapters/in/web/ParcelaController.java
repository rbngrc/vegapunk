package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.parcela.ParcelaApplicationService;
import com.somacyl.vegapunk.application.parcela.dto.ActualizarParcelaRequest;
import com.somacyl.vegapunk.application.parcela.dto.ImportarParcelaSigpacRequest;
import com.somacyl.vegapunk.application.parcela.dto.ParcelaResponse;
import com.somacyl.vegapunk.application.parcela.dto.RegistrarParcelaRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/parcelas")
@RequiredArgsConstructor
public class ParcelaController {

    private final ParcelaApplicationService parcelaService;

    /**
     * POST para crear manualmente una parcela. Este se mantiene.
     */
    @PostMapping
    public ResponseEntity<ParcelaResponse> registrarParcela(@Valid @RequestBody RegistrarParcelaRequest request) {
        ParcelaResponse parcelaCreada = parcelaService.registrarParcela(request);
        return ResponseEntity.created(URI.create("/api/v1/parcelas/" + parcelaCreada.getId()))
                .body(parcelaCreada);
    }

    /**
     * GET para obtener datos de parcelas.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ParcelaResponse> obtenerParcelaPorId(@PathVariable UUID id) {
        return parcelaService.obtenerParcelaPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<Page<ParcelaResponse>> obtenerTodasLasParcelas(Pageable pageable) {
        Page<ParcelaResponse> parcelas = parcelaService.obtenerTodasLasParcelas(pageable);
        return ResponseEntity.ok(parcelas);
    }

    @GetMapping("/search/intersects")
    public ResponseEntity<List<ParcelaResponse>> buscarParcelasQueIntersectan(
            @RequestParam("areaWkt") String areaWkt) {
        List<ParcelaResponse> parcelas = parcelaService.buscarParcelasQueIntersectan(areaWkt);
        return ResponseEntity.ok(parcelas);
    }

    /**
     * PUT para actualizar una parcela existente.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ParcelaResponse> actualizarParcela(
            @PathVariable UUID id,
            @Valid @RequestBody ActualizarParcelaRequest request) {
        return parcelaService.actualizarParcela(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST para importar una parcela desde datos SIGPAC (GeoJSON).
     */
    @PostMapping("/import")
    public ResponseEntity<ParcelaResponse> importarParcelaSigpac(@RequestBody ImportarParcelaSigpacRequest request) {
        ParcelaResponse parcelaCreada = parcelaService.importarParcelaSigpac(request);
        return ResponseEntity.created(URI.create("/api/v1/parcelas/" + parcelaCreada.getId()))
                .body(parcelaCreada);
    }

    /**
     * DELETE para eliminar una parcela.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarParcela(@PathVariable UUID id) {
        boolean fueEliminada = parcelaService.eliminarParcela(id);
        return fueEliminada ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }


}
