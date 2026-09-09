package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.domain.port.out.WfsClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Slf4j
public class IdecylWfsClient implements WfsClient {

    private static final String WFS_URL = "https://idecyl.jcyl.es/geoserver/ows";
    private static final String TYPE_NAME = "lc:sigpac_cyl_2020_recintos";
    private static final String[] GEOM_COLUMNS = {"the_geom", "geom", "geometry", "wkb_geometry"};

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    @Override
    public String getGeoJsonPorMunicipio(double x, double y) {
        List<CompletableFuture<String>> futures = new ArrayList<>();

        for (String geomCol : GEOM_COLUMNS) {
            String cqlFilter = String.format(Locale.US, "INTERSECTS(%s, SRID=4326; POINT(%f %f))", geomCol, x, y);
            String encodedCql = URLEncoder.encode(cqlFilter, StandardCharsets.UTF_8);
            String encodedTypeName = URLEncoder.encode(TYPE_NAME, StandardCharsets.UTF_8);

            String requestUrl = WFS_URL +
                    "?service=WFS" +
                    "&version=2.0.0" +
                    "&request=GetFeature" +
                    "&typeNames=" + encodedTypeName +
                    "&outputFormat=application/json" +
                    "&srsName=EPSG:4326" +
                    "&CQL_FILTER=" + encodedCql;

            futures.add(CompletableFuture.supplyAsync(() -> {
                try {
                    log.debug("WFS paralelo con columna {}: {}", geomCol, requestUrl);
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(requestUrl))
                            .timeout(Duration.ofSeconds(2))
                            .GET()
                            .build();
                    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                    String responseBody = response.body();
                    if (responseBody.trim().startsWith("{")) {
                        log.info("WFS respondió correctamente con columna {}", geomCol);
                        return responseBody;
                    }
                    log.warn("WFS con columna {} no devolvió JSON ({} chars): {}", geomCol, responseBody.length(), responseBody.substring(0, Math.min(515, responseBody.length())));
                } catch (Exception e) {
                    log.warn("WFS con columna {} falló: {}", geomCol, e.getMessage());
                }
                return null;
            }));
        }

        long deadline = System.currentTimeMillis() + 2000;
        while (System.currentTimeMillis() < deadline) {
            for (CompletableFuture<String> f : futures) {
                try {
                    String result = f.get(100, TimeUnit.MILLISECONDS);
                    if (result != null) return result;
                } catch (TimeoutException ignored) {
                } catch (Exception ignored) {}
            }
        }

        throw new RuntimeException("WFS no devolvió resultados para coordenadas (" + x + ", " + y + ")");
    }

}
