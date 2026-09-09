package com.somacyl.vegapunk.application.parcela;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class SigpacCacheService {

    private static final String CACHE_ROOT = "C:\\sigpac_cache";
    private static final String HOT_CACHE_DIR = CACHE_ROOT + "\\hot_cache";
    private static final Duration HOT_CACHE_TTL = Duration.ofDays(7);

    private final ObjectMapper objectMapper;
    private final GeometryFactory geometryFactory;

    public SigpacCacheService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.geometryFactory = new GeometryFactory();
    }

    @PostConstruct
    public void ensureDirectories() {
        try {
            Files.createDirectories(Paths.get(HOT_CACHE_DIR));
        } catch (IOException e) {
            log.warn("No se pudo crear directorio hot_cache: {}", e.getMessage());
        }
    }

    public Optional<String> buscarParcelaPorPunto(double lat, double lng, String provincia, String municipio, String rc) {
        if (provincia == null || provincia.isBlank() || municipio == null || municipio.isBlank()) {
            log.debug("Sin provincia/municipio, saltando cache local");
            return Optional.empty();
        }

        long t0 = System.currentTimeMillis();
        log.debug("buscarParcelaPorPunto({}, {}, '{}', '{}', rc='{}')", lat, lng, provincia, municipio, rc);

        if (rc != null && !rc.isBlank()) {
            Path hotPath = Paths.get(HOT_CACHE_DIR, rc + ".json");
            log.debug("  Hot cache path: {}", hotPath.toAbsolutePath());
            Optional<String> hotHit = buscarEnHotCache(rc);
            if (hotHit.isPresent()) {
                log.info("Hot cache hit para RC {} ({}ms)", rc, System.currentTimeMillis() - t0);
                return hotHit;
            }
            log.debug("  Hot cache miss para RC {}", rc);
        }

        Optional<String> result = buscarEnGeoJsonMunicipal(lat, lng, provincia, municipio);
        if (result.isPresent()) {
            log.info("Cache local encontró parcela en {}\\{} ({}ms)", provincia, municipio, System.currentTimeMillis() - t0);
            if (rc != null && !rc.isBlank()) {
                String enriched = enriquecerConRC(result.get(), rc);
                guardarEnHotCache(rc, enriched);
                return Optional.of(enriched);
            }
            return result;
        }

        log.debug("Cache local no encontró parcela en {}\\{} para ({}, {})", provincia, municipio, lat, lng);
        return Optional.empty();
    }

    private Optional<String> buscarEnHotCache(String rc) {
        try {
            Path hotPath = Paths.get(HOT_CACHE_DIR, rc + ".json");
            if (Files.exists(hotPath)) {
                String content = Files.readString(hotPath);
                if (content != null && !content.isBlank()) {
                    return Optional.of(content);
                }
            }
        } catch (IOException e) {
            log.trace("Hot cache miss para RC {}: {}", rc, e.getMessage());
        }
        return Optional.empty();
    }

    private void guardarEnHotCache(String rc, String geojson) {
        try {
            Path hotPath = Paths.get(HOT_CACHE_DIR, rc + ".json");
            Files.writeString(hotPath, geojson);
            log.debug("Guardado hot cache para RC {} ({} bytes)", rc, geojson.length());
        } catch (IOException e) {
            log.warn("No se pudo guardar hot cache para RC {}: {}", rc, e.getMessage());
        }
    }

    private String enriquecerConRC(String geojson, String rc) {
        try {
            JsonNode root = objectMapper.readTree(geojson);
            JsonNode features = root.path("features");
            if (features.isArray() && features.size() > 0) {
                ObjectNode feature = (ObjectNode) features.get(0);
                ObjectNode props = (ObjectNode) feature.path("properties");
                if (!props.has("referenciaCatastral") || props.path("referenciaCatastral").asText("").isBlank()) {
                    props.put("referenciaCatastral", rc);
                }
            }
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            log.warn("Error enriqueciendo con RC {}: {}", rc, e.getMessage());
            return geojson;
        }
    }

    private Optional<String> buscarEnGeoJsonMunicipal(double lat, double lng, String provincia, String municipio) {
        Path basePath = Paths.get(CACHE_ROOT, provincia.toUpperCase(), municipio.toUpperCase());
        if (!Files.exists(basePath)) {
            log.debug("No existe cache para {}\\{}", provincia, municipio);
            return Optional.empty();
        }

        // Buscar archivos resultado.geojson: primero en subdirectorios, luego en ruta directa
        List<Path> geoJsonFiles = new ArrayList<>();
        try (Stream<Path> dirs = Files.list(basePath)) {
            dirs.filter(Files::isDirectory)
                .map(dir -> dir.resolve("resultado.geojson"))
                .filter(Files::exists)
                .forEach(geoJsonFiles::add);
        } catch (IOException e) {
            log.warn("Error escaneando subdirectorios en {}\\{}: {}", provincia, municipio, e.getMessage());
        }
        // Ruta directa (backward compatibility)
        Path directPath = basePath.resolve("resultado.geojson");
        if (Files.exists(directPath) && !geoJsonFiles.contains(directPath)) {
            geoJsonFiles.add(directPath);
        }

        if (geoJsonFiles.isEmpty()) {
            log.debug("No se encontraron archivos resultado.geojson en {}\\{}", provincia, municipio);
            return Optional.empty();
        }

        Point point = geometryFactory.createPoint(new Coordinate(lng, lat));

        for (Path geoJsonPath : geoJsonFiles) {
            long fileSize = 0;
            try { fileSize = Files.size(geoJsonPath); } catch (IOException ignored) {}
            log.debug("  Cache file: {} ({} bytes)", geoJsonPath.toAbsolutePath(), fileSize);

            try {
                String content = Files.readString(geoJsonPath);
                JsonNode root = objectMapper.readTree(content);
                JsonNode features = root.path("features");
                if (!features.isArray()) {
                    log.warn("  Cache file sin features array: {}", geoJsonPath.toAbsolutePath());
                    continue;
                }
                int totalFeatures = features.size();
                log.debug("  Cache file: {} features, point=({}, {})", totalFeatures, lat, lng);

                int checked = 0;
                for (JsonNode feature : features) {
                    checked++;
                    JsonNode geometry = feature.path("geometry");
                    if (geometry.isMissingNode()) continue;

                    if (!puntoEnGeometria(geometry, point)) continue;

                    log.debug("  Feature #{} matched (de {})", checked - 1, totalFeatures);
                    JsonNode origProps = feature.path("properties");
                    log.info("  ✓ Match: referencia='{}', provincia='{}', municipio='{}', poligono='{}', parcela='{}'",
                            origProps.path("REFERENCIA").asText(""),
                            origProps.path("PROVINCIA").asText(""),
                            origProps.path("MUNICIPIO").asText(""),
                            origProps.path("POLIGONO").asText(""),
                            origProps.path("PARCELA").asText(""));

                    ObjectNode fc = objectMapper.createObjectNode();
                    fc.put("type", "FeatureCollection");
                    ArrayNode outFeatures = fc.putArray("features");

                    ObjectNode outFeature = outFeatures.addObject();
                    outFeature.put("type", "Feature");
                    outFeature.set("geometry", geometry.deepCopy());

                    ObjectNode props = outFeature.putObject("properties");
                    props.put("area", origProps.path("SUPERFICIE").asDouble(0));
                    props.put("fuente", "cache-local");
                    props.put("referencia", origProps.path("REFERENCIA").asText(""));
                    props.put("provincia", origProps.path("PROVINCIA").asText(""));
                    props.put("municipio", origProps.path("MUNICIPIO").asText(""));
                    props.put("poligono", origProps.path("POLIGONO").asText(""));
                    props.put("parcela", origProps.path("PARCELA").asText(""));

                    return Optional.of(objectMapper.writeValueAsString(fc));
                }

                log.debug("  Ninguna de {} features coincide con el punto ({}, {}) en {}",
                        totalFeatures, lat, lng, geoJsonPath.toAbsolutePath());
            } catch (IOException e) {
                log.warn("Error leyendo cache {}: {}", geoJsonPath.toAbsolutePath(), e.getMessage());
            } catch (Exception e) {
                log.warn("Error en point-in-polygon para {}: {}", geoJsonPath.toAbsolutePath(), e.getMessage());
            }
        }

        return Optional.empty();
    }

    private boolean puntoEnGeometria(JsonNode geometry, Point point) {
        String type = geometry.path("type").asText();
        JsonNode coordinates = geometry.path("coordinates");
        if ("Polygon".equals(type)) {
            return puntoEnAnilloExterior(coordinates, point);
        } else if ("MultiPolygon".equals(type)) {
            for (int i = 0; i < coordinates.size(); i++) {
                if (puntoEnAnilloExterior(coordinates.get(i), point)) return true;
            }
        }
        return false;
    }

    private boolean puntoEnAnilloExterior(JsonNode rings, Point point) {
        if (!rings.isArray() || rings.size() == 0) return false;
        JsonNode outerRing = rings.get(0);
        if (!outerRing.isArray() || outerRing.size() < 4) return false;

        Polygon polygon = construirPoligono(outerRing);
        return polygon != null && polygon.contains(point);
    }

    private Polygon construirPoligono(JsonNode ringCoords) {
        try {
            Coordinate[] coords = new Coordinate[ringCoords.size()];
            for (int i = 0; i < ringCoords.size(); i++) {
                JsonNode coord = ringCoords.get(i);
                double x = coord.get(0).asDouble();
                double y = coord.get(1).asDouble();
                coords[i] = new Coordinate(x, y);
            }
            LinearRing shell = geometryFactory.createLinearRing(coords);
            return geometryFactory.createPolygon(shell);
        } catch (Exception e) {
            log.trace("Error construyendo polígono JTS: {}", e.getMessage());
            return null;
        }
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void limpiarHotCache() {
        log.info("Iniciando limpieza programada de hot_cache (>{} días)", HOT_CACHE_TTL.toDays());
        try {
            Path hotDir = Paths.get(HOT_CACHE_DIR);
            if (!Files.exists(hotDir)) return;

            Instant cutoff = Instant.now().minus(HOT_CACHE_TTL);
            int deleted = 0;
            int total = 0;

            try (Stream<Path> files = Files.list(hotDir)) {
                for (Path file : (Iterable<Path>) files::iterator) {
                    total++;
                    try {
                        FileTime lastModified = Files.getLastModifiedTime(file);
                        if (lastModified.toInstant().isBefore(cutoff)) {
                            Files.delete(file);
                            deleted++;
                        }
                    } catch (IOException e) {
                        log.trace("No se pudo eliminar {}: {}", file, e.getMessage());
                    }
                }
            }

            log.info("Limpieza hot_cache: {} archivos ({} eliminados de {})", total, deleted, HOT_CACHE_TTL.toDays());
        } catch (IOException e) {
            log.warn("Error durante limpieza de hot_cache: {}", e.getMessage());
        }
    }
}
