package com.somacyl.vegapunk.application.parcela;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.somacyl.vegapunk.domain.port.out.WfsClient;
import com.somacyl.vegapunk.domain.port.out.WmsClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class SigpacDataService {

    private final WfsClient wfsClient;
    private final WmsClient wmsClient;
    private final ObjectMapper objectMapper;
    private final SigpacCacheService sigpacCacheService;
    private final UbicacionService ubicacionService;

    private static final String[] INSPIRE_WFS_URLS = {
            "https://ovc.catastro.meh.es/INSPIRE/CP/GetFeature.aspx",
            "https://ovc.catastro.meh.es/inspire/CP/GetFeature.aspx",
            "https://ovc.catastro.hacienda.gob.es/INSPIRE/CP/GetFeature.aspx",
            "https://www.catastro.hacienda.gob.es/INSPIRE/CP/wfs"
    };

    private static final String WMS_CATASTRO_URL = "https://ovc.catastro.meh.es/Cartografia/WMS/ServidorWMS.aspx";

    private static final Pattern RC_FULL_PATTERN = Pattern.compile("\\b(\\d{7}[A-Z]\\d{4}[A-Z]\\d{4}[A-Z0-9]{2})\\b");
    private static final Pattern RC_OLD_PATTERN = Pattern.compile("\\b(\\d{5}[A-Z]\\d{8})\\b");
    private static final Pattern RC_DIGITS_PATTERN = Pattern.compile("(\\d{14,})");
    private static final Pattern ID_PARCELA_XML_PATTERN = Pattern.compile("<[^:]*:?ID[_]?PARCELA[^>]*>([^<]+)</[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern RC_LABEL_PATTERN = Pattern.compile("(?:Referencia\\s*[Cc]atastral|RC)[^:]*:\\s*(\\S+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern RC_IN_ANCHOR_PATTERN = Pattern.compile("<a[^>]*>([A-Z0-9]{14,20})</a>", Pattern.CASE_INSENSITIVE);

    private static final Pattern AREA_SUPERFICIE_PATTERN = Pattern.compile("(?:Superficie gráfica|Superficie|Área gráfica|Área)[^:]*:\\s*([\\d.,]+)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern AREA_GSD_PATTERN = Pattern.compile("<gsd:area[^>]*>([\\d.]+)</gsd:area>", Pattern.CASE_INSENSITIVE);

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36";

    private static final Pattern GML_POSLIST_PATTERN = Pattern.compile("<gml:posList[^>]*>([\\d.\\-\\s]+)</gml:posList>", Pattern.CASE_INSENSITIVE);
    private static final Pattern GML_COORDS_PATTERN = Pattern.compile("<gml:coordinates[^>]*>([\\d.,\\-\\s]+)</gml:coordinates>", Pattern.CASE_INSENSITIVE);
    private static final Pattern GML_POS_PATTERN = Pattern.compile("<gml:pos[^>]*>([\\d.\\-\\s]+)</gml:pos>", Pattern.CASE_INSENSITIVE);

    private static final Pattern GML_EXTERIOR_POSLIST_PATTERN = Pattern.compile(
            "<gml:exterior>\\s*<gml:LinearRing>\\s*<gml:posList[^>]*>([\\d.\\-\\s]+)</gml:posList>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern GML_RING_POSLIST_PATTERN = Pattern.compile(
            "<gml:LinearRing>\\s*<gml:posList[^>]*>([\\d.\\-\\s]+)</gml:posList>\\s*</gml:LinearRing>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern POSLIST_NO_PREFIX_PATTERN = Pattern.compile(
            "<posList[^>]*>([\\d.\\-\\s]+)</posList>", Pattern.CASE_INSENSITIVE);
    private static final Pattern POLYGON_COORDS_PATTERN = Pattern.compile(
            "<gml:coordinates[^>]*>([\\d.,\\-\\s]+)</gml:coordinates>", Pattern.CASE_INSENSITIVE);
    private static final Pattern DEL_MUNI_PATTERN = Pattern.compile("[?&]del=(\\d+)&muni=(\\d+)", Pattern.CASE_INSENSITIVE);

    private static final HttpClient HTTP_CLIENT = createRelaxedHttpClient();

    private record ParcelaData(String rc, double area, String del, String muni) {
        static ParcelaData EMPTY = new ParcelaData(null, 0, null, null);
    }

    private static HttpClient createRelaxedHttpClient() {
        try {
            TrustManager[] trustAll = new TrustManager[]{new X509TrustManager() {
                public void checkClientTrusted(X509Certificate[] chain, String authType) {}
                public void checkServerTrusted(X509Certificate[] chain, String authType) {}
                public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            }};
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAll, new java.security.SecureRandom());
            return HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();
        } catch (Exception e) {
            log.warn("No se pudo crear SSLContext relajado, usando HttpClient por defecto", e);
            return HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();
        }
    }

    public String obtenerGeoJsonPorCoordenadas(double x, double y) {
        return wmsClient.getGeoJsonPorCoordenadas(x, y);
    }

    public String obtenerGeoJsonPorMunicipio(double codigoProvincia, double codigoMunicipio) {
        return wfsClient.getGeoJsonPorMunicipio(codigoProvincia, codigoMunicipio);
    }

    public String obtenerParcelaPorCoordenadas(double lat, double lng, String provincia, String municipio) {
        log.info("=== obtenerParcelaPorCoordenadas: lat={}, lng={}, provincia={}, municipio={} ===", lat, lng, provincia, municipio);
        ObjectNode debug = objectMapper.createObjectNode();

        // Etapa 1: IDECyL WFS (solo Castilla y León)
        boolean wfsOk = false;
        try {
            String sigpacResult = wfsClient.getGeoJsonPorMunicipio(lng, lat);
            JsonNode root = objectMapper.readTree(sigpacResult);
            JsonNode features = root.path("features");
            if (features.isArray() && features.size() > 0) {
                enrichSIGPACProperties(features);
                wfsOk = true;
                log.info("✓ Etapa 1 - SIGPAC WFS encontró {} parcelas en ({}, {})", features.size(), lat, lng);
                debug.put("etapa1", "WFS_OK");
                debug.put("wfs_features", features.size());
                return addDebugToResponse(sigpacResult, debug);
            } else {
                log.warn("✗ Etapa 1 - SIGPAC WFS no encontró parcelas en ({}, {})", lat, lng);
                debug.put("etapa1", "WFS_VACIO");
            }
        } catch (Exception e) {
            log.warn("✗ Etapa 1 - SIGPAC WFS falló para ({}, {}): {}", lat, lng, e.getMessage());
            debug.put("etapa1", "WFS_ERROR: " + e.getMessage());
        }

        // Etapa 2: Obtener RC y área vía Catastro WMS GetFeatureInfo
        ParcelaData parcelaData = null;
        try {
            parcelaData = obtenerRCDeCatastro(lat, lng);
            if (parcelaData != null && parcelaData.rc() != null && !parcelaData.rc().isBlank()) {
                debug.put("etapa2", "RC_OK");
                debug.put("rc", parcelaData.rc());
                if (parcelaData.area() > 0) debug.put("area_catastro", parcelaData.area());
                log.info("✓ Etapa 2 - RC obtenido de Catastro WMS: {} área={}", parcelaData.rc(), parcelaData.area());
            } else {
                debug.put("etapa2", "RC_NO_ENCONTRADO");
                log.warn("✗ Etapa 2 - No se pudo obtener RC de Catastro WMS en ({}, {})", lat, lng);
            }
        } catch (Exception e) {
            debug.put("etapa2", "RC_ERROR: " + e.getMessage());
            log.warn("✗ Etapa 2 - Catastro GetFeatureInfo falló para ({}, {}): {}", lat, lng, e.getMessage());
        }

        String rc = (parcelaData != null) ? parcelaData.rc() : null;
        double areaFromCatastro = (parcelaData != null) ? parcelaData.area() : 0;
        String del = (parcelaData != null) ? parcelaData.del() : null;
        String muni = (parcelaData != null) ? parcelaData.muni() : null;

        // Resolver provincia/municipio: primero del frontend, luego de Catastro codes
        String provNombre = (provincia != null && !provincia.isBlank()) ? provincia : null;
        String muniNombre = (municipio != null && !municipio.isBlank()) ? municipio : null;
        if (provNombre != null && muniNombre != null) {
            log.debug("Usando provincia/municipio del frontend: {} / {}", provNombre, muniNombre);
        }
        if ((provNombre == null || muniNombre == null) && del != null && muni != null) {
            log.info("Resolviendo provincia/municipio desde Catastro: del='{}', muni='{}'", del, muni);
            String nombreProv = ubicacionService.obtenerNombreProvincia(del);
            String codigoCompleto;
            try {
                codigoCompleto = del + String.format("%03d", Integer.parseInt(muni));
            } catch (NumberFormatException e) {
                codigoCompleto = del + muni;
            }
            String nombreMuni = ubicacionService.obtenerNombreMunicipio(codigoCompleto);
            log.info("  UbicacionService: del='{}' → provincia='{}', codigoCompleto='{}' → municipio='{}'", del, nombreProv, codigoCompleto, nombreMuni);
            if (nombreProv != null && nombreMuni != null) {
                if (provNombre == null) provNombre = nombreProv.toUpperCase();
                if (muniNombre == null) muniNombre = nombreMuni.toUpperCase();
                log.info("Resuelto provincia/municipio desde Catastro: del={}→{}, muni={}→{}", del, provNombre, muni, muniNombre);
                debug.put("prov_catastro", provNombre);
                debug.put("muni_catastro", muniNombre);
            } else {
                log.warn("No se pudo resolver provincia/municipio desde Catastro: del='{}'→'{}', muni='{}'→'{}'", del, nombreProv, muni, nombreMuni);
            }
        }

        if (rc == null || rc.isBlank()) {
            if (provNombre != null && muniNombre != null) {
                log.info("≈ Etapa 2.5 - Sin RC, intentando cache local con punto ({}, {}) en {}/{}", lat, lng, provNombre, muniNombre);
                try {
                    Optional<String> cacheResult = sigpacCacheService.buscarParcelaPorPunto(lat, lng, provNombre, muniNombre, null);
                    if (cacheResult.isPresent()) {
                        log.info("✓ Etapa 2.5 - Cache local encontró parcela sin RC en ({}, {})", lat, lng);
                        debug.put("etapa2_5", "CACHE_LOCAL_OK_SIN_RC");
                        String enriched = enrichWithWmsRcIfMissing(cacheResult.get(), "");
                        return addDebugToResponse(enriched, debug);
                    }
                } catch (Exception e) {
                    log.warn("✗ Etapa 2.5 - Cache local falló: {}", e.getMessage());
                    debug.put("etapa2_5", "CACHE_ERROR: " + e.getMessage());
                }
            }
            return addDebugToResponse("{\"type\":\"FeatureCollection\",\"features\":[]}", debug);
        }

        // Etapa 2.5: Cache local (punto-en-polígono en GeoJSON municipal)
        if (provNombre != null && muniNombre != null) {
            log.info("≈ Etapa 2.5 - Buscando en cache local {}\\{} para RC {} en ({}, {})", provNombre, muniNombre, rc, lat, lng);
            try {
                Optional<String> cacheResult = sigpacCacheService.buscarParcelaPorPunto(lat, lng, provNombre, muniNombre, rc);
                if (cacheResult.isPresent()) {
                    log.info("✓ Etapa 2.5 - Cache local encontró parcela para RC {}", rc);
                    debug.put("etapa2_5", "CACHE_LOCAL_OK");
                    return addDebugToResponse(cacheResult.get(), debug);
                }
                debug.put("etapa2_5", "CACHE_LOCAL_NO_MATCH");
                log.info("≈ Etapa 2.5 - Cache local no encontró parcela para RC {} en {}\\{}", rc, provNombre, muniNombre);
            } catch (Exception e) {
                log.warn("✗ Etapa 2.5 - Cache local falló: {}", e.getMessage());
                debug.put("etapa2_5", "CACHE_ERROR: " + e.getMessage());
            }
        } else {
            debug.put("etapa2_5", "SIN_PROVINCIA_MUNICIPIO");
            log.warn("≈ Etapa 2.5 - No se pudo resolver provincia/municipio (frontend ni Catastro)");
        }

        // Etapa 3: Obtener geometría vía INSPIRE WFS
        try {
            Optional<String> geometry = obtenerGeometriaPorRC(rc, lat, lng);
            if (geometry.isPresent()) {
                try {
                    JsonNode geoJson = objectMapper.readTree(geometry.get());
                    JsonNode features = geoJson.path("features");
                    if (features.isArray() && features.size() > 0) {
                        addRCToFeatures(features, rc, areaFromCatastro);
                        log.info("✓ Etapa 3 - INSPIRE WFS devolvió geometría para RC {}", rc);
                        debug.put("etapa3", "INSPIRE_OK");
                        return addDebugToResponse(geometry.get(), debug);
                    }
                } catch (Exception e) {
                    log.warn("✗ Etapa 3 - Error parseando GeoJSON de INSPIRE para RC {}: {}", rc, e.getMessage());
                    debug.put("etapa3", "INSPIRE_PARSE_ERROR: " + e.getMessage());
                }
            } else {
                debug.put("etapa3", "INSPIRE_NO_RESPONDE");
                log.warn("✗ Etapa 3 - INSPIRE WFS no devolvió geometría para RC {}", rc);
            }
        } catch (Exception e) {
            debug.put("etapa3", "INSPIRE_ERROR: " + e.getMessage());
            log.warn("✗ Etapa 3 - INSPIRE WFS falló para RC {}: {}", rc, e.getMessage());
        }

        // Etapa 4: Fallback con Point (RC conocido, sin geometría)
        String etapasFallidas = String.format("WFS=%s, RC=%s, Cache=%s, INSPIRE=%s",
                debug.path("etapa1").asText("?"), debug.path("etapa2").asText("?"),
                debug.path("etapa2_5").asText("?"), debug.path("etapa3").asText("?"));
        log.warn("⬇ Etapa 4 - Fallback Point para RC {} en ({}, {}). provNombre='{}', muniNombre='{}'. Etapas: {}",
                rc, lat, lng, provNombre, muniNombre, etapasFallidas);
        debug.put("etapa4", "FALLBACK_POINT");
        String fallback = buildFeatureCollectionFromRC(rc, lat, lng, areaFromCatastro, provNombre, muniNombre);
        if (fallback != null) return addDebugToResponse(fallback, debug);

        return addDebugToResponse("{\"type\":\"FeatureCollection\",\"features\":[]}", debug);
    }

    public Optional<String> obtenerGeometriaPorRC(String referenciaCatastral, Double lat, Double lng) {
        if (referenciaCatastral == null || referenciaCatastral.isBlank()) {
            log.warn("obtenerGeometriaPorRC: RC nulo o vacío");
            return Optional.empty();
        }

        log.debug("obtenerGeometriaPorRC: rc={}, lat={}, lng={}", referenciaCatastral, lat, lng);

        for (int idx = 0; idx < INSPIRE_WFS_URLS.length; idx++) {
            String baseUrl = INSPIRE_WFS_URLS[idx];
            try {
                String url = baseUrl +
                        "?service=WFS&version=2.0.0&request=GetFeature" +
                        "&typeNames=cp:CadastralParcel" +
                        "&srsName=EPSG:4326" +
                        "&outputFormat=application/json" +
                        "&count=1" +
                        "&cql_filter=nationalCadastralReference='" + referenciaCatastral + "'";

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

                HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                String body = response.body();
                int statusCode = response.statusCode();
                log.debug("INSPIRE WFS #{}: status={}, bodyLen={}, url={}", idx, statusCode, body != null ? body.length() : 0, baseUrl);
                if (body != null && !body.contains("ExceptionReport")) {
                    try {
                        JsonNode wfsResponse = objectMapper.readTree(body);
                        JsonNode features = wfsResponse.path("features");
                        int featureCount = features.isArray() ? features.size() : 0;
                        if (featureCount > 0) {
                            log.info("  ✓ INSPIRE WFS #{}: {} features para RC {}", idx, featureCount, referenciaCatastral);
                            return Optional.of(body);
                        }
                        log.debug("  INSPIRE WFS #{}: {} features (vacío)", idx, featureCount);
                    } catch (Exception e) {
                        log.debug("INSPIRE WFS #{} respuesta no es JSON ({}), intentando parsear XML", idx, body.length());
                        Optional<String> xmlGeoJson = parseInspireXmlToGeoJson(body, referenciaCatastral);
                        if (xmlGeoJson.isPresent()) {
                            log.info("  ✓ INSPIRE WFS #{}: XML parseado correctamente para RC {}", idx, referenciaCatastral);
                            return xmlGeoJson;
                        }
                        log.warn("  INSPIRE WFS #{}: XML parse falló para RC {}", idx, referenciaCatastral);
                    }
                } else if (body != null && body.contains("ExceptionReport")) {
                    log.warn("INSPIRE WFS #{}: ExceptionReport ({} chars) desde {}", idx, body.length(), baseUrl);
                }
            } catch (Exception e) {
                log.warn("INSPIRE WFS #{} falló para URL {}: {}", idx, baseUrl, e.getMessage());
            }
        }

        // Fallback: devolver Point si tenemos lat/lng
        if (lat != null && lng != null) {
            log.warn("INSPIRE WFS no disponible ({} URLs), usando fallback Point para RC {} en ({}, {})",
                    INSPIRE_WFS_URLS.length, referenciaCatastral, lat, lng);
            String fallback = buildFeatureCollectionFromRC(referenciaCatastral, lat, lng, 0, null, null);
            if (fallback != null) {
                log.info("  ✓ Fallback Point creado para RC {}", referenciaCatastral);
                return Optional.of(fallback);
            }
        }

        log.warn("obtenerGeometriaPorRC: no se pudo obtener geometría para RC {}", referenciaCatastral);
        return Optional.empty();
    }

    private Optional<String> parseInspireXmlToGeoJson(String xml, String rc) {
        try {
            // Intentar extraer área del INSPIRE GML
            double area = 0;
            Matcher areaMatcher = AREA_GSD_PATTERN.matcher(xml);
            if (areaMatcher.find()) {
                try { area = Double.parseDouble(areaMatcher.group(1).trim()); } catch (Exception ignored) {}
            }
            if (area <= 0) {
                area = extractAreaFromText(xml);
            }

            // Probar todos los patrones GML en orden
            Pattern[] patterns = {
                GML_EXTERIOR_POSLIST_PATTERN,
                GML_RING_POSLIST_PATTERN,
                GML_POSLIST_PATTERN,
                POSLIST_NO_PREFIX_PATTERN,
                GML_COORDS_PATTERN,
                POLYGON_COORDS_PATTERN
            };

            for (Pattern pattern : patterns) {
                Matcher m = pattern.matcher(xml);
                if (m.find()) {
                    String[] rawCoords = m.group(1).trim().split("\\s+");
                    return Optional.of(buildPolygonFromCoords(rawCoords, rc, true, area));
                }
            }

            // Intentar extraer pos (GML 3.2, puntos individuales)
            List<String> posList = new ArrayList<>();
            Matcher pm = GML_POS_PATTERN.matcher(xml);
            while (pm.find()) {
                posList.add(pm.group(1).trim());
            }
            if (posList.size() >= 3) {
                String[] coords = new String[posList.size() * 2];
                for (int i = 0; i < posList.size(); i++) {
                    String[] parts = posList.get(i).split("\\s+");
                    coords[i * 2] = parts[0];
                    coords[i * 2 + 1] = parts.length > 1 ? parts[1] : "0";
                }
                return Optional.of(buildPolygonFromCoords(coords, rc, true, area));
            }
        } catch (Exception e) {
            log.warn("Error parseando XML INSPIRE: {}", e.getMessage());
        }

        // Debug: log primer KB del XML si no se pudo parsear
        if (xml != null && !xml.isEmpty()) {
            log.debug("INSPIRE XML sin parsear ({} chars): {}", xml.length(),
                xml.substring(0, Math.min(1000, xml.length())));
        }
        return Optional.empty();
    }

    private double calcularAreaShoelace(List<double[]> pts) {
        if (pts.size() < 3) return 0;
        double area = 0;
        int n = pts.size();
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double[] p1 = pts.get(i);
            double[] p2 = pts.get(j);
            double x1 = p1[0] * 111320 * Math.cos(Math.toRadians(p1[1]));
            double y1 = p1[1] * 111320;
            double x2 = p2[0] * 111320 * Math.cos(Math.toRadians(p2[1]));
            double y2 = p2[1] * 111320;
            area += x1 * y2 - x2 * y1;
        }
        return Math.abs(area) / 2.0;
    }

    private String buildPolygonFromCoords(String[] rawCoords, String rc, boolean paired, double area) {
        try {
            ObjectNode fc = objectMapper.createObjectNode();
            fc.put("type", "FeatureCollection");
            ArrayNode features = fc.putArray("features");
            ObjectNode feature = features.addObject();
            feature.put("type", "Feature");
            ObjectNode geometry = feature.putObject("geometry");
            geometry.put("type", "Polygon");
            ArrayNode rings = geometry.putArray("coordinates");
            ArrayNode ring = rings.addArray();

            List<double[]> pts = new ArrayList<>();
            for (int i = 0; i + 1 < rawCoords.length; i += 2) {
                double lon = Double.parseDouble(rawCoords[i]);
                double lat = Double.parseDouble(rawCoords[i + 1]);
                pts.add(new double[]{lon, lat});
            }

            if (pts.size() < 3) return null;

            double[] first = pts.get(0);
            double[] last = pts.get(pts.size() - 1);
            if (Math.abs(first[0] - last[0]) > 0.000001 || Math.abs(first[1] - last[1]) > 0.000001) {
                pts.add(new double[]{first[0], first[1]});
            }

            if (area <= 0) {
                area = calcularAreaShoelace(pts);
            }

            for (double[] pt : pts) {
                ArrayNode coord = ring.addArray();
                coord.add(pt[0]);
                coord.add(pt[1]);
            }

            ObjectNode props = feature.putObject("properties");
            props.put("referenciaCatastral", rc);
            props.put("area", area);
            props.put("fuente", "inspire-wfs");
            props.put("nombre", "Parcela " + rc);

            return objectMapper.writeValueAsString(fc);
        } catch (Exception e) {
            log.warn("Error construyendo polígono desde GML: {}", e.getMessage());
            return null;
        }
    }

    private ParcelaData obtenerRCDeCatastro(double lat, double lng) {
        long t0 = System.currentTimeMillis();
        double[] merc = wgs84To3857(lng, lat);
        double deltaM = 200;
        String bbox3857 = (merc[0] - deltaM) + "," + (merc[1] - deltaM) + "," + (merc[0] + deltaM) + "," + (merc[1] + deltaM);
        // WMS 1.1.1 / SRS: bbox en orden (minx,miny,maxx,maxy) = (lng,lat)
        String bbox4326 = (lng - 0.001) + "," + (lat - 0.001) + "," + (lng + 0.001) + "," + (lat + 0.001);
        // WMS 1.3.0 / CRS=EPSG:4326: bbox en orden (miny,minx,maxy,maxx) = (lat,lng)
        String bbox4326_130 = (lat - 0.001) + "," + (lng - 0.001) + "," + (lat + 0.001) + "," + (lng + 0.001);

        List<CompletableFuture<ParcelaData>> futures = new ArrayList<>();
        String[] labels = {"A (3857)", "B (4326)", "C (1.3.0)", "D (INSPIRE)"};
        int[] success = {0, 0, 0, 0};
        log.debug("  Lanzando estrategias A/B/C/D en paralelo");
        log.debug("  bbox3857={}, bbox4326={}, bbox4326_130={}", bbox3857, bbox4326, bbox4326_130);

        // Estrategia A: WMS 1.1.1 + SRS=EPSG:3857
        futures.add(CompletableFuture.supplyAsync(() -> {
            long ta = System.currentTimeMillis();
            ParcelaData r = probarGetFeatureInfo("1.1.1", "SRS", "EPSG:3857", bbox3857);
            if (r != null) { success[0] = 1; log.info("  ✓ RC encontrado con A (3857) en {}ms área={}", System.currentTimeMillis() - ta, r.area()); }
            else log.debug("  ✗ Estrategia A (3857) sin resultado en {}ms", System.currentTimeMillis() - ta);
            return r;
        }));

        // Estrategia B: WMS 1.1.1 + SRS=EPSG:4326
        futures.add(CompletableFuture.supplyAsync(() -> {
            long tb = System.currentTimeMillis();
            ParcelaData r = probarGetFeatureInfo("1.1.1", "SRS", "EPSG:4326", bbox4326);
            if (r != null) { success[1] = 1; log.info("  ✓ RC encontrado con B (4326) en {}ms área={}", System.currentTimeMillis() - tb, r.area()); }
            else log.debug("  ✗ Estrategia B (4326) sin resultado en {}ms", System.currentTimeMillis() - tb);
            return r;
        }));

        // Estrategia C: WMS 1.3.0 + CRS=EPSG:4326 + I/J (bbox en orden lat,lng)
        futures.add(CompletableFuture.supplyAsync(() -> {
            long tc = System.currentTimeMillis();
            ParcelaData r = probarGetFeatureInfo("1.3.0", "CRS", "EPSG:4326", bbox4326_130, "I=100&J=100");
            if (r != null) { success[2] = 1; log.info("  ✓ RC encontrado con C (1.3.0) en {}ms área={}", System.currentTimeMillis() - tc, r.area()); }
            else log.debug("  ✗ Estrategia C (1.3.0) sin resultado en {}ms", System.currentTimeMillis() - tc);
            return r;
        }));

        // Estrategia D: INSPIRE WFS con filtro espacial
        futures.add(CompletableFuture.supplyAsync(() -> {
            long td = System.currentTimeMillis();
            String rc = obtenerRCDeINSPIRE(lat, lng);
            if (rc != null) {
                success[3] = 1;
                log.info("  ✓ RC encontrado con D (INSPIRE WFS) en {}ms", System.currentTimeMillis() - td);
                return new ParcelaData(rc, 0, null, null);
            }
            log.debug("  ✗ Estrategia D (INSPIRE) sin resultado en {}ms", System.currentTimeMillis() - td);
            return null;
        }));

        long deadline = System.currentTimeMillis() + 8000;
        long preferDeadline = System.currentTimeMillis() + 800; // esperar 800ms por resultado con del/muni (estrategias A/B tardan ~250-320ms)
        ParcelaData fallbackResult = null;
        String fallbackLabel = null;

        while (System.currentTimeMillis() < deadline) {
            for (CompletableFuture<ParcelaData> f : futures) {
                try {
                    ParcelaData result = f.get(100, TimeUnit.MILLISECONDS);
                    if (result != null) {
                        // Preferir resultados con del y muni (los que permiten cache local)
                        if (result.del() != null && result.muni() != null) {
                            String winner = "?";
                            for (int i = 0; i < success.length; i++) if (success[i] == 1) { winner = labels[i]; break; }
                            log.info("obtenerRCDeCatastro: {}ms, winner={}, rc={}, area={}, del={}, muni={}",
                                    System.currentTimeMillis() - t0, winner, result.rc(), result.area(), result.del(), result.muni());
                            return result;
                        }
                        // Sin del/muni: guardar como fallback y esperar 250ms por uno mejor
                        if (fallbackResult == null) {
                            fallbackResult = result;
                            for (int i = 0; i < success.length; i++) if (success[i] == 1) { fallbackLabel = labels[i]; break; }
                            log.debug("  Resultado sin del/muni (winner={}), esperando hasta {}ms por uno mejor",
                                    fallbackLabel, preferDeadline - System.currentTimeMillis());
                        }
                    }
                } catch (java.util.concurrent.TimeoutException ignored) {
                } catch (Exception ignored) {}
            }
            // Si tenemos fallback pero ya pasó el plazo preferente, devolverlo
            if (fallbackResult != null && System.currentTimeMillis() >= preferDeadline) {
                log.info("obtenerRCDeCatastro: {}ms, winner={} (sin del/muni), rc={}, area={}",
                        System.currentTimeMillis() - t0, fallbackLabel, fallbackResult.rc(), fallbackResult.area());
                return fallbackResult;
            }
        }

        // Si acabó el deadline total, devolver fallback si existe
        if (fallbackResult != null) {
            log.warn("  RC encontrado fuera de plazo (fallback) con {}: rc={}", fallbackLabel, fallbackResult.rc());
            return fallbackResult;
        }

        // Etapa E: fallback con 3857 y bbox mayor (Catastro solo soporta bien EPSG:3857)
        log.warn("  Estrategias A/B/C/D fallaron, intentando Etapa E (3857+bbox grande)…");
        double deltaMLarge = 500;
        String bbox3857Large = (merc[0] - deltaMLarge) + "," + (merc[1] - deltaMLarge) + "," + (merc[0] + deltaMLarge) + "," + (merc[1] + deltaMLarge);
        String[] largeInfoFormats = {"text/html", "text/plain"};
        for (String urlBase : new String[]{WMS_CATASTRO_URL, WMS_CATASTRO_URL.replace("https://", "http://")}) {
            for (String format : largeInfoFormats) {
                try {
                    String url = urlBase +
                            "?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetFeatureInfo" +
                            "&LAYERS=PARCELA&QUERY_LAYERS=PARCELA&STYLES=Default" +
                            "&BBOX=" + bbox3857Large +
                            "&SRS=EPSG:3857" +
                            "&WIDTH=300&HEIGHT=300&X=150&Y=150" +
                            "&INFO_FORMAT=" + format +
                            "&FEATURE_COUNT=5";
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .header("User-Agent", USER_AGENT)
                            .timeout(Duration.ofSeconds(5))
                            .GET()
                            .build();
                    HttpResponse<String> resp = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                    String body = resp.body();
                    if (body != null && !body.isBlank() && !body.contains("<ServiceException")) {
                        ParcelaData data = extractParcelaData(body);
                        if (data != null) {
                            log.info("  ✓ RC encontrado con Etapa E (3857+bbox grande) en {}ms: rc={}, del={}, muni={}",
                                    System.currentTimeMillis() - t0, data.rc(), data.del(), data.muni());
                            return data;
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        log.warn("  RC no encontrado en {}ms para ({}, {}), resultados: A={}, B={}, C={}, D={}, E=✗",
                System.currentTimeMillis() - t0, lat, lng, success[0], success[1], success[2], success[3]);
        return null;
    }

    private String obtenerRCDeINSPIRE(double lat, double lng) {
        String cqlFilter = "INTERSECTS(geometry, SRID=4326;POINT(" + lng + " " + lat + "))";
        log.debug("obtenerRCDeINSPIRE: cqlFilter={}", cqlFilter);
        for (int idx = 0; idx < INSPIRE_WFS_URLS.length; idx++) {
            String baseUrl = INSPIRE_WFS_URLS[idx];
            try {
                String url = baseUrl +
                        "?service=WFS&version=2.0.0&request=GetFeature" +
                        "&typeNames=cp:CadastralParcel" +
                        "&srsName=EPSG:4326" +
                        "&outputFormat=application/json" +
                        "&count=1" +
                        "&cql_filter=" + java.net.URLEncoder.encode(cqlFilter, java.nio.charset.StandardCharsets.UTF_8);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

                HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                String body = response.body();
                int statusCode = response.statusCode();
                log.debug("  INSPIRE WFS RC #{}: status={}, bodyLen={}, url={}", idx, statusCode, body != null ? body.length() : 0, baseUrl);
                if (body != null && !body.contains("ExceptionReport")) {
                    JsonNode wfsResponse = objectMapper.readTree(body);
                    JsonNode features = wfsResponse.path("features");
                    int featureCount = features.isArray() ? features.size() : 0;
                    if (features.isArray() && featureCount > 0) {
                        JsonNode props = features.get(0).path("properties");
                        String rc = props.path("nationalCadastralReference").asText(null);
                        if (rc != null && isValidRC(rc)) {
                            log.info("  ✓ INSPIRE WFS RC encontrado en URL #{}: rc={}", idx, rc);
                            return rc;
                        }
                        String localId = props.path("localId").asText(null);
                        if (localId != null && isValidRC(localId)) {
                            log.info("  ✓ INSPIRE WFS RC (localId) encontrado en URL #{}: rc={}", idx, localId);
                            return localId;
                        }
                        log.warn("  INSPIRE WFS #{}: {} features pero sin RC válido", idx, featureCount);
                    } else {
                        log.debug("  INSPIRE WFS #{}: {} features (vacío)", idx, featureCount);
                    }
                } else if (body != null && body.contains("ExceptionReport")) {
                    log.warn("  INSPIRE WFS #{}: ExceptionReport ({} chars): {}…", idx, body.length(), body.substring(0, Math.min(200, body.length())));
                }
            } catch (Exception e) {
                log.warn("obtenerRCDeINSPIRE falló para URL #{} {}: {}", idx, baseUrl, e.getMessage());
            }
        }
        log.warn("obtenerRCDeINSPIRE: ninguna URL devolvió RC válido para ({}, {})", lat, lng);
        return null;
    }

    private ParcelaData probarGetFeatureInfo(String version, String crsParam, String crsValue, String bbox) {
        return probarGetFeatureInfo(version, crsParam, crsValue, bbox, "X=100&Y=100");
    }

    private ParcelaData probarGetFeatureInfo(String version, String crsParam, String crsValue, String bbox, String pixelParam) {
        String[] infoFormats = {"text/html", "text/plain", "application/vnd.ogc.gml", "text/xml", "application/vnd.ogc.wms_xml"};
        String srscrs = "CRS".equalsIgnoreCase(crsParam) ? "CRS" : "SRS";

        String[] urls = {
                WMS_CATASTRO_URL,
                WMS_CATASTRO_URL.replace("https://", "http://")
        };

        List<CompletableFuture<ParcelaData>> futures = new ArrayList<>();

        for (String urlBase : urls) {
            for (String format : infoFormats) {
                String url = urlBase +
                        "?SERVICE=WMS&VERSION=" + version + "&REQUEST=GetFeatureInfo" +
                        "&LAYERS=PARCELA&QUERY_LAYERS=PARCELA&STYLES=Default" +
                        "&BBOX=" + bbox +
                        "&" + srscrs + "=" + crsValue +
                        "&WIDTH=200&HEIGHT=200&" + pixelParam +
                        "&INFO_FORMAT=" + format +
                        "&FEATURE_COUNT=5";

                futures.add(CompletableFuture.supplyAsync(() -> {
                    try {
                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .header("User-Agent", USER_AGENT)
                                .timeout(Duration.ofSeconds(3))
                                .GET()
                                .build();
                        HttpResponse<String> resp = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                        String body = resp.body();
                        if (body != null && !body.isBlank()) {
                            ParcelaData data = extractParcelaData(body);
                            if (data != null) {
                                if (data.area() <= 0) {
                                    log.warn("  RC encontrado pero área=0 ({} chars, {}/{}): {}…",
                                            body.length(), version, format,
                                            body.substring(0, Math.min(200, body.length())));
                                }
                                return data;
                            }
                            log.warn("  extractRC falló para GFI ({} chars) [v={}, {}={}, {}]: {}…",
                                    body.length(), version, srscrs, crsValue, format,
                                    body.substring(0, Math.min(500, body.length())));
                            log.warn("  URL: {}", url);
                        }
                    } catch (Exception e) {
                        log.trace("  fallo {}-{} {}: {}", version, format, urlBase, e.getMessage());
                    }
                    return null;
                }));
            }
        }

        long deadline = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < deadline) {
            for (CompletableFuture<ParcelaData> f : futures) {
                try {
                    ParcelaData result = f.get(100, TimeUnit.MILLISECONDS);
                    if (result != null) return result;
                } catch (java.util.concurrent.TimeoutException ignored) {
                } catch (Exception ignored) {}
            }
        }

        return null;
    }

    /**
     * Proyecta coordenadas WGS84 (lon, lat) a Web Mercator EPSG:3857 (x, y en metros).
     */
    private double[] wgs84To3857(double lon, double lat) {
        double x = lon * 20037508.34 / 180.0;
        double y = Math.log(Math.tan((90.0 + lat) * Math.PI / 360.0)) / (Math.PI / 180.0);
        y = y * 20037508.34 / 180.0;
        return new double[]{x, y};
    }

    private ParcelaData extractParcelaData(String text) {
        if (text == null || text.isBlank()) return null;
        log.debug("extractParcelaData: {} chars", text.length());

        // Descartar respuestas de error del WMS (ServiceException) — contienen dígitos falsos que Pattern 6 capturaría
        if (text.contains("<ServiceExceptionReport") || text.contains("<ServiceException")) {
            log.debug("  Respuesta es ServiceException, saltando extractParcelaData");
            return null;
        }

        String rc = null;
        String del = null;
        String muni = null;

        Matcher delMuniMatcher = DEL_MUNI_PATTERN.matcher(text);
        if (delMuniMatcher.find()) {
            del = delMuniMatcher.group(1);
            muni = delMuniMatcher.group(2);
            log.debug("  Extraído del={}, muni={} del HTML de Catastro", del, muni);
        }

        // Pattern 1: XML tag <ID_PARCELA> o <IdParcela>
        Matcher xmlMatcher = ID_PARCELA_XML_PATTERN.matcher(text);
        if (xmlMatcher.find()) {
            String candidate = xmlMatcher.group(1).trim();
            boolean valid = isValidRC(candidate);
            log.debug("  Pattern 1 (XML) candidate='{}' → isValidRC={}", candidate, valid);
            if (valid) rc = candidate;
        }

        // Pattern 2: "Referencia Catastral:" or "RC:" label
        if (rc == null) {
            Matcher labelMatcher = RC_LABEL_PATTERN.matcher(text);
            if (labelMatcher.find()) {
                String candidate = labelMatcher.group(1).trim();
                boolean valid = isValidRC(candidate);
                log.debug("  Pattern 2 (label) candidate='{}' → isValidRC={}", candidate, valid);
                if (valid) rc = candidate;
            } else log.debug("  Pattern 2 (label) no match");
        }

        // Pattern 3: Full RC format (7 digits + letter + 4 digits + letter + 4 digits + 2 alphanum)
        if (rc == null) {
            Matcher fullMatcher = RC_FULL_PATTERN.matcher(text);
            if (fullMatcher.find()) {
                rc = fullMatcher.group(1).trim();
                log.debug("  Pattern 3 (full) matched: rc='{}'", rc);
            } else log.debug("  Pattern 3 (full) no match");
        }

        // Pattern 4: Old RC format (5 digits + letter + 8 digits)
        if (rc == null) {
            Matcher oldMatcher = RC_OLD_PATTERN.matcher(text);
            if (oldMatcher.find()) {
                rc = oldMatcher.group(1).trim();
                log.debug("  Pattern 4 (old) matched: rc='{}'", rc);
            } else log.debug("  Pattern 4 (old) no match");
        }

        // Pattern 5: Anchor tag con RC (formato Catastro WMS)
        if (rc == null) {
            Matcher anchorMatcher = RC_IN_ANCHOR_PATTERN.matcher(text);
            if (anchorMatcher.find()) {
                rc = anchorMatcher.group(1).trim();
                log.debug("  Pattern 5 (anchor) matched: rc='{}'", rc);
            } else log.debug("  Pattern 5 (anchor) no match");
        }

        // Pattern 6: Bare 14+ digits
        if (rc == null) {
            Matcher digitsMatcher = RC_DIGITS_PATTERN.matcher(text);
            if (digitsMatcher.find()) {
                String candidate = digitsMatcher.group(1).trim();
                log.debug("  Pattern 6 (digits) candidate='{}' len={}", candidate, candidate.length());
                if (candidate.length() >= 14) rc = candidate;
            } else log.debug("  Pattern 6 (digits) no match");
        }

        // Pattern 7: JSON/HTML con "idParcela" o "parcelaCatastral"
        if (rc == null) {
            Pattern jsonRcPattern = Pattern.compile("\"(?:idParcela|parcelaCatastral|referenciaCatastral)\"\\s*:\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
            Matcher jsonMatcher = jsonRcPattern.matcher(text);
            if (jsonMatcher.find()) {
                String candidate = jsonMatcher.group(1).trim();
                boolean valid = isValidRC(candidate);
                log.debug("  Pattern 7 (json) candidate='{}' → isValidRC={}", candidate, valid);
                if (valid) rc = candidate;
            } else log.debug("  Pattern 7 (json) no match");
        }

        if (rc == null) {
            log.warn("  extractParcelaData: ningún patrón encontró RC ({} chars)", text.length());
            return null;
        }

        double area = extractAreaFromText(text);
        log.info("  extractParcelaData → rc='{}', area={}, del='{}', muni='{}'", rc, area, del, muni);
        return new ParcelaData(rc, area, del, muni);
    }

    private double extractAreaFromText(String text) {
        try {
            // Pattern 1: HTML table: <td>Superficie gráfica</td><td>123.456,78</td>
            Matcher m1 = Pattern.compile("Superficie\\s*gráfica</td>\\s*<td[^>]*>([\\d.,]+)</td>", Pattern.CASE_INSENSITIVE).matcher(text);
            if (m1.find()) { double a = parseSpanishNumber(m1.group(1).trim()); if (a > 0) return a; }

            // Pattern 2: HTML table: <td>Superficie</td><td>123456</td>
            Matcher m2 = Pattern.compile("Superficie</td>\\s*<td[^>]*>([\\d.,]+)</td>", Pattern.CASE_INSENSITIVE).matcher(text);
            if (m2.find()) { double a = parseSpanishNumber(m2.group(1).trim()); if (a > 0) return a; }

            // Pattern 3: Label format: Superficie gráfica: 123.456,78
            Matcher m3 = AREA_SUPERFICIE_PATTERN.matcher(text);
            if (m3.find()) { double a = parseSpanishNumber(m3.group(1).trim()); if (a > 0) return a; }

            // Pattern 4: Número seguido de m²
            Matcher m4 = Pattern.compile("([\\d.,]+)\\s*m²", Pattern.CASE_INSENSITIVE).matcher(text);
            if (m4.find()) { double a = parseSpanishNumber(m4.group(1).trim()); if (a > 0) return a; }

            // Pattern 5: Número seguido de m2 (sin superíndice)
            Matcher m5 = Pattern.compile("([\\d.,]+)\\s*m[2²]", Pattern.CASE_INSENSITIVE).matcher(text);
            if (m5.find()) { double a = parseSpanishNumber(m5.group(1).trim()); if (a > 0) return a; }
        } catch (Exception e) {
            log.trace("No se pudo extraer área: {}", e.getMessage());
        }
        return 0;
    }

    /**
     * Convierte un número en formato español (ej. "1.234,56") a double.
     */
    private double parseSpanishNumber(String s) {
        if (s == null || s.isBlank()) return 0;
        // Eliminar puntos (separador de miles)
        String normalized = s.replace(".", "");
        // Reemplazar coma por punto (separador decimal)
        normalized = normalized.replace(",", ".");
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            log.trace("No se pudo parsear número español '{}': {}", s, e.getMessage());
            return 0;
        }
    }

    private boolean isValidRC(String rc) {
        if (rc == null || rc.isBlank()) return false;
        rc = rc.trim();
        return rc.length() >= 14 && rc.length() <= 20;
    }

    private void enrichSIGPACProperties(JsonNode features) {
        if (!features.isArray()) return;
        for (JsonNode feature : features) {
            ObjectNode props = (ObjectNode) feature.path("properties");
            if (props == null || props.isMissingNode()) continue;

            if (!props.has("referenciaCatastral") && props.has("rc")) {
                props.put("referenciaCatastral", props.path("rc").asText());
            }
            if (!props.has("area") && props.has("area_calculada")) {
                props.put("area", props.path("area_calculada").asDouble());
            }
            props.put("fuente", "sigpac");
        }
    }

    private void addRCToFeatures(JsonNode features, String rc, double areaFromCatastro) {
        if (!features.isArray()) return;
        for (JsonNode feature : features) {
            ObjectNode props = (ObjectNode) feature.path("properties");
            if (props == null || props.isMissingNode()) continue;
            if (!props.has("referenciaCatastral") || props.path("referenciaCatastral").isNull()) {
                props.put("referenciaCatastral", rc);
            }
            if (areaFromCatastro > 0 && (!props.has("area") || props.path("area").asDouble() == 0)) {
                props.put("area", areaFromCatastro);
            }
            props.put("fuente", "catastro");
        }
    }

    private String addDebugToResponse(String geojson, ObjectNode debug) {
        try {
            ObjectNode root = (ObjectNode) objectMapper.readTree(geojson);
            root.set("_debug", debug);
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            log.warn("Error añadiendo _debug a respuesta: {}", e.getMessage());
            return geojson;
        }
    }

    private String enrichWithWmsRcIfMissing(String geojson, String wmsRc) {
        if (wmsRc == null || wmsRc.isBlank()) return geojson;
        try {
            JsonNode root = objectMapper.readTree(geojson);
            JsonNode features = root.path("features");
            if (features.isArray() && features.size() > 0) {
                ObjectNode feature = (ObjectNode) features.get(0);
                ObjectNode props = (ObjectNode) feature.path("properties");
                if (!props.has("referenciaCatastral") || props.path("referenciaCatastral").asText("").isBlank()) {
                    props.put("referenciaCatastral", wmsRc);
                } else if (props.path("referenciaCatastral").asText("").length() != wmsRc.length()) {
                    props.put("referenciaCatastral", wmsRc);
                }
                if (!props.has("nombre") || props.path("nombre").asText("").isBlank()) {
                    props.put("nombre", "Parcela " + wmsRc);
                }
            }
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            log.trace("Error enriqueciendo GeoJSON con RC: {}", e.getMessage());
            return geojson;
        }
    }

    public String proxyWmsRequest(String url) {
        try {
            log.debug("Proxy WMS request: {}", url);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            return response.body();
        } catch (Exception e) {
            log.warn("Proxy WMS falló: {}", e.getMessage());
            return null;
        }
    }

    private String buildFeatureCollectionFromRC(String rc, double lat, double lng, double area, String provNombre, String muniNombre) {
        try {
            ObjectNode fc = objectMapper.createObjectNode();
            fc.put("type", "FeatureCollection");
            ArrayNode features = fc.putArray("features");
            ObjectNode feature = features.addObject();
            feature.put("type", "Feature");
            ObjectNode geometry = feature.putObject("geometry");
            geometry.put("type", "Point");
            ArrayNode coords = geometry.putArray("coordinates");
            coords.add(lng);
            coords.add(lat);
            ObjectNode props = feature.putObject("properties");
            props.put("referenciaCatastral", rc);
            props.put("area", area);
            props.put("fuente", "rc-manual");
            props.put("nombre", "Parcela " + rc);
            if (provNombre != null) props.put("PROVINCIA", provNombre);
            if (muniNombre != null) props.put("MUNICIPIO", muniNombre);
            return objectMapper.writeValueAsString(fc);
        } catch (Exception e) {
            log.warn("Error construyendo FeatureCollection para RC {}", rc, e);
            return null;
        }
    }
}
