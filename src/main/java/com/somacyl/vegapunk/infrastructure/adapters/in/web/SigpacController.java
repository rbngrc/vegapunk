package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.parcela.SigpacDataService;
import com.somacyl.vegapunk.application.parcela.UbicacionService;
import com.somacyl.vegapunk.application.parcela.dto.MunicipioDTO;
import com.somacyl.vegapunk.application.parcela.dto.ProvinciaDTO;

import com.somacyl.vegapunk.application.parcela.dto.SigpacParcelaDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/v1/sigpac")
@RequiredArgsConstructor
@Slf4j
public class SigpacController {

    private final SigpacDataService sigpacDataService;
    private final UbicacionService ubicacionService;

    @GetMapping("/recintos")
    public ResponseEntity<String> obtenerRecintos(
            @RequestParam double provincia,
            @RequestParam double municipio
    ) {
        log.info("→ GET /recintos provincia={}, municipio={}", provincia, municipio);
        String geojson = sigpacDataService.obtenerGeoJsonPorMunicipio(provincia, municipio);
        log.info("← GET /recintos {} bytes", geojson != null ? geojson.length() : 0);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(geojson);
    }

    @GetMapping("/recintos-coordenadas")
    public ResponseEntity<String> obtenerRecintosPorCoordenadas(
            @RequestParam double x,
            @RequestParam double y
    ) {
        log.info("→ GET /recintos-coordenadas x={}, y={}", x, y);
        String geojson = sigpacDataService.obtenerGeoJsonPorCoordenadas(x, y);
        log.info("← GET /recintos-coordenadas {} bytes", geojson != null ? geojson.length() : 0);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(geojson);
    }

    @GetMapping("/provincias")
    public ResponseEntity<List<ProvinciaDTO>> getProvincias() {
        List<ProvinciaDTO> provincias = ubicacionService.obtenerProvincias();
        log.info("→ GET /provincias → {} provincias", provincias.size());
        return ResponseEntity.ok(provincias);
    }

    @GetMapping("/municipios")
    public ResponseEntity<List<MunicipioDTO>> getMunicipiosPorProvincia(
            @RequestParam String codigoProvincia) {
        List<MunicipioDTO> municipios = ubicacionService.obtenerMunicipiosPorProvincia(codigoProvincia);
        log.info("→ GET /municipios codigoProvincia={} → {} municipios", codigoProvincia, municipios.size());
        return ResponseEntity.ok(municipios);
    }

    @GetMapping("/parcela-geometry")
    public ResponseEntity<String> obtenerGeometriaPorRC(
            @RequestParam("rc") String referenciaCatastral,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        log.info("→ GET /parcela-geometry rc={}, lat={}, lng={}", referenciaCatastral, lat, lng);
        Optional<String> result = sigpacDataService.obtenerGeometriaPorRC(referenciaCatastral, lat, lng);
        boolean found = result.isPresent();
        log.info("← GET /parcela-geometry rc={} → encontrada={}", referenciaCatastral, found);
        return result.map(geoJson -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(geoJson))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body("{\"error\":\"No se pudo obtener la geometría de la parcela. El servicio INSPIRE no está disponible.\"}"));
    }

    @GetMapping("/parcela-por-click")
    public ResponseEntity<String> obtenerParcelaPorCoordenadas(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(required = false) String provincia,
            @RequestParam(required = false) String municipio
    ) {
        log.info("→ GET /parcela-por-click lat={}, lng={}, provincia={}, municipio={}", lat, lng, provincia, municipio);
        String geojson = sigpacDataService.obtenerParcelaPorCoordenadas(lat, lng, provincia, municipio);
        boolean tieneFeatures = geojson != null && geojson.contains("\"features\"");
        log.info("← GET /parcela-por-click {} bytes, tieneFeatures={}", geojson != null ? geojson.length() : 0, tieneFeatures);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(geojson);
    }

    @GetMapping("/wms-proxy")
    public ResponseEntity<String> wmsProxy(@RequestParam("url") String url) {
        log.info("→ GET /wms-proxy url={}", url.length() > 200 ? url.substring(0, 200) + "..." : url);
        String result = sigpacDataService.proxyWmsRequest(url);
        log.info("← GET /wms-proxy → {} bytes", result != null ? result.length() : 0);
        if (result != null) {
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .body(result);
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body("Error al consultar el WMS de Catastro");
    }

    @GetMapping(value = "/geojson", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getGeoJsonByMunicipio(
            @RequestParam String provincia,
            @RequestParam String municipio) {
        Path basePath = Path.of("C:\\sigpac_cache", provincia.toUpperCase(), municipio.toUpperCase());
        log.info("→ GET /geojson provincia={}, municipio={} → basePath={}", provincia, municipio, basePath);

        if (!Files.exists(basePath)) {
            log.warn("← GET /geojson NOT_FOUND basePath={}", basePath);
            return ResponseEntity.notFound().build();
        }

        // Buscar resultado.geojson en subdirectorios primero, luego ruta directa
        List<Path> candidates = new ArrayList<>();
        try (Stream<Path> dirs = Files.list(basePath)) {
            dirs.filter(Files::isDirectory)
                .map(dir -> dir.resolve("resultado.geojson"))
                .filter(Files::exists)
                .forEach(candidates::add);
        } catch (IOException e) {
            log.warn("Error escaneando subdirectorios en {}: {}", basePath, e.getMessage());
        }
        Path directPath = basePath.resolve("resultado.geojson");
        if (Files.exists(directPath) && !candidates.contains(directPath)) {
            candidates.add(directPath);
        }

        if (candidates.isEmpty()) {
            log.warn("← GET /geojson NOT_FOUND no resultado.geojson en {}", basePath);
            return ResponseEntity.notFound().build();
        }

        // Usar el primer resultado.geojson encontrado
        Path filePath = candidates.get(0);
        log.info("  → usando: {}", filePath.toAbsolutePath());
        try {
            String content = Files.readString(filePath);
            log.info("← GET /geojson {} bytes", content.length());
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(content);
        } catch (IOException e) {
            log.warn("← GET /geojson ERROR path={}: {}", filePath.toAbsolutePath(), e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
}
