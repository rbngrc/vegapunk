package com.somacyl.vegapunk.application.parcela;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somacyl.vegapunk.application.parcela.dto.ActualizarParcelaRequest;
import com.somacyl.vegapunk.application.parcela.dto.ImportarParcelaSigpacRequest;
import com.somacyl.vegapunk.application.parcela.dto.ParcelaResponse;
import com.somacyl.vegapunk.application.parcela.dto.RegistrarParcelaRequest;
import com.somacyl.vegapunk.domain.model.parcela.Geolocalizacion;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import com.somacyl.vegapunk.domain.port.out.ParcelaRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.io.ParseException;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ParcelaApplicationService {

    private final ParcelaRepository parcelaRepository;
    private final WKTReader wktReader;
    private final WKTWriter wktWriter;

    @Transactional
    public ParcelaResponse registrarParcela(RegistrarParcelaRequest request) {
        Geolocalizacion geolocalizacion = null;
        if (request.getWktGeolocalizacion() != null && !request.getWktGeolocalizacion().isBlank()) {
            try {
                Geometry geometry = wktReader.read(request.getWktGeolocalizacion());
                geolocalizacion = new Geolocalizacion(geometry);
            } catch (ParseException e) {
                throw new IllegalArgumentException("El formato WKT de la geolocalización es inválido.", e);
            }
        }
        Parcela nuevaParcela = Parcela.crearNueva(request.getNombre(), geolocalizacion);
        parcelaRepository.guardar(nuevaParcela);
        return mapToParcelaResponse(nuevaParcela);
    }

    @Transactional(readOnly = true)
    public Optional<ParcelaResponse> obtenerParcelaPorId(UUID id) {
        return parcelaRepository.buscarPorId(new ParcelaId(id))
                .map(this::mapToParcelaResponse);
    }

    @Transactional(readOnly = true)
    public Page<ParcelaResponse> obtenerTodasLasParcelas(Pageable pageable) {
        Page<Parcela> parcelaPage = parcelaRepository.buscarTodas(pageable);
        return parcelaPage.map(this::mapToParcelaResponse);
    }

    @Transactional(readOnly = true)
    public List<ParcelaResponse> buscarParcelasQueIntersectan(String wktAreaDeBusqueda) {
        Geolocalizacion areaDeBusqueda;
        try {
            Geometry geometria = wktReader.read(wktAreaDeBusqueda);
            areaDeBusqueda = new Geolocalizacion(geometria);
        } catch (ParseException e) {
            throw new IllegalArgumentException("El formato WKT del área de búsqueda es inválido.", e);
        }

        return parcelaRepository.buscarIntersectando(areaDeBusqueda)
                .stream()
                .map(this::mapToParcelaResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ParcelaResponse importarParcelaSigpac(ImportarParcelaSigpacRequest request) {
        if (request.getGeometria() == null || request.getGeometria().isBlank()) {
            throw new IllegalArgumentException("La geometría es obligatoria.");
        }

        Geolocalizacion geolocalizacion = new Geolocalizacion(geoJsonToGeometry(request.getGeometria()));

        // Usar nombre del request si se proporciona, sino generar uno automático
        String nombre = request.getNombre();
        if (nombre == null || nombre.isBlank()) {
            nombre = request.getRecinto() != null ? "Recinto " + request.getRecinto() : "Parcela SIGPAC";
            if (request.getParcela() != null) {
                nombre = "Parcela " + request.getParcela();
            }
        }

        Parcela parcela = Parcela.importarDeCatastro(
                request.getReferenciaCatastral(),
                request.getArea(),
                geolocalizacion
        );

        // Si se proporcionó nombre personalizado, sobrescribir el que puso importarDeCatastro
        if (nombre != null) {
            parcela.cambiarNombre(nombre);
        }

        parcelaRepository.guardar(parcela);
        return mapToParcelaResponse(parcela);
    }

    private Geometry geoJsonToGeometry(String geoJson) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(geoJson);
            String type = root.get("type").asText();
            GeometryFactory gf = new GeometryFactory();

            switch (type) {
                case "Polygon":
                    return parseGeoJsonPolygon(gf, root.get("coordinates"));
                case "MultiPolygon":
                    int numPolygons = root.get("coordinates").size();
                    Polygon[] polygons = new Polygon[numPolygons];
                    for (int i = 0; i < numPolygons; i++) {
                        polygons[i] = parseGeoJsonPolygon(gf, root.get("coordinates").get(i));
                    }
                    return gf.createMultiPolygon(polygons);
                case "Point":
                    return gf.createPoint(new Coordinate(
                            root.get("coordinates").get(0).asDouble(),
                            root.get("coordinates").get(1).asDouble()
                    ));
                default:
                    throw new IllegalArgumentException("Tipo GeoJSON no soportado: " + type);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Error al parsear GeoJSON: " + e.getMessage(), e);
        }
    }

    private Polygon parseGeoJsonPolygon(GeometryFactory gf, JsonNode coords) {
        LinearRing shell = parseGeoJsonRing(gf, coords.get(0));
        LinearRing[] holes = new LinearRing[coords.size() - 1];
        for (int i = 1; i < coords.size(); i++) {
            holes[i - 1] = parseGeoJsonRing(gf, coords.get(i));
        }
        return gf.createPolygon(shell, holes);
    }

    private LinearRing parseGeoJsonRing(GeometryFactory gf, JsonNode points) {
        Coordinate[] coords = new Coordinate[points.size()];
        for (int i = 0; i < points.size(); i++) {
            coords[i] = new Coordinate(points.get(i).get(0).asDouble(), points.get(i).get(1).asDouble());
        }
        return gf.createLinearRing(coords);
    }

    @Transactional
    public Optional<ParcelaResponse> actualizarParcela(UUID id, ActualizarParcelaRequest request) {
        return parcelaRepository.buscarPorId(new ParcelaId(id))
                .map(parcelaExistente -> {
                    parcelaExistente.cambiarNombre(request.getNombre());
                    parcelaExistente.actualizarDatosBasicos(
                            request.getReferenciaCatastral(),
                            request.getMunicipio(),
                            request.getProvincia()
                    );
                    parcelaExistente.actualizarCertificaciones(
                            request.getDeforestacionOk(),
                            request.getProduccionLegalOk(),
                            request.getCertificacionPefc(),
                            request.getCodigoCertificacionPefc(),
                            request.getFechaAuditoriaPefc(),
                            request.getFechaVencimientoPefc(),
                            request.getCertificacionSure(),
                            request.getCodigoCertificacionSure(),
                            request.getFechaAuditoriaSure(),
                            request.getFechaVencimientoSure()
                    );
                    parcelaRepository.guardar(parcelaExistente);
                    return mapToParcelaResponse(parcelaExistente);
                });
    }

    @Transactional
    public boolean eliminarParcela(UUID id) {
        Optional<Parcela> parcelaOpt = parcelaRepository.buscarPorId(new ParcelaId(id));
        if (parcelaOpt.isPresent()) {
            parcelaRepository.eliminarPorId(new ParcelaId(id));
            return true;
        } else {
            return false;
        }
    }

    private ParcelaResponse mapToParcelaResponse(Parcela parcela) {
        String wktGeolocalizacion = null;
        if (parcela.getGeolocalizacion() != null && parcela.getGeolocalizacion().getGeometry() != null) {
            wktGeolocalizacion = wktWriter.write(parcela.getGeolocalizacion().getGeometry());
        }

        boolean tieneGeom = parcela.getGeolocalizacion() != null;
        boolean tieneRc = parcela.getReferenciaCatastral() != null && !parcela.getReferenciaCatastral().isBlank();

        return ParcelaResponse.builder()
                .id(parcela.getId().getValue())
                .nombre(parcela.getNombre())
                .wktGeolocalizacion(wktGeolocalizacion)
                .referenciaCatastral(parcela.getReferenciaCatastral())
                .areaMetrosCuadrados(parcela.getAreaMetrosCuadrados())
                .municipio(parcela.getMunicipio())
                .provincia(parcela.getProvincia())
                .eudrCompliant(tieneGeom && tieneRc)
                .deforestacionOk(parcela.getDeforestacionOk())
                .produccionLegalOk(parcela.getProduccionLegalOk())
                .certificacionPefc(parcela.getCertificacionPefc())
                .codigoCertificacionPefc(parcela.getCodigoCertificacionPefc())
                .fechaAuditoriaPefc(parcela.getFechaAuditoriaPefc())
                .fechaVencimientoPefc(parcela.getFechaVencimientoPefc())
                .certificacionSure(parcela.getCertificacionSure())
                .codigoCertificacionSure(parcela.getCodigoCertificacionSure())
                .fechaAuditoriaSure(parcela.getFechaAuditoriaSure())
                .fechaVencimientoSure(parcela.getFechaVencimientoSure())
                .build();
    }
}