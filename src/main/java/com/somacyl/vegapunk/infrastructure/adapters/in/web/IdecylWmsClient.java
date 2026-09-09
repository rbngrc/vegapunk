package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.domain.port.out.WfsClient;
import com.somacyl.vegapunk.domain.port.out.WmsClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Service
@Slf4j
public class IdecylWmsClient implements WmsClient {

    private static final String WMS_URL = "https://idecyl.jcyl.es/geoserver/ows";
    private static final String LAYER_NAME = "lc:sigpac_cyl_2020_recintos";

    @Override
    public String getGeoJsonPorCoordenadas(double x, double y) {
        try {
            // Define el bounding box alrededor del punto (puedes ajustar el tamaño según la precisión deseada)
            double delta = 0.0001;
            double minX = x - delta;
            double minY = y - delta;
            double maxX = x + delta;
            double maxY = y + delta;

            // Construye los parámetros para GetFeatureInfo
            String bbox = minX + "," + minY + "," + maxX + "," + maxY;
            int width = 101;
            int height = 101;
            int i = width / 2;
            int j = height / 2;

            String requestUrl = WMS_URL +
                    "?service=WMS" +
                    "&version=1.3.0" +
                    "&request=GetFeatureInfo" +
                    "&layers=" + URLEncoder.encode(LAYER_NAME, StandardCharsets.UTF_8) +
                    "&query_layers=" + URLEncoder.encode(LAYER_NAME, StandardCharsets.UTF_8) +
                    "&styles=" +
                    "&bbox=" + bbox +
                    "&crs=EPSG:4326" +
                    "&width=" + width +
                    "&height=" + height +
                    "&info_format=application/json" +
                    "&i=" + i +
                    "&j=" + j;

            log.info("🌐 Llamando a WMS GetFeatureInfo: {}", requestUrl);

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(requestUrl))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            String responseBody = response.body();
            if (!responseBody.trim().startsWith("{")) {
                log.error("⚠️ Respuesta inesperada del WMS:\n{}", responseBody);
                throw new RuntimeException("El WMS no devolvió JSON válido");
            }

            return responseBody;

        } catch (Exception e) {
            log.error("❌ Error obteniendo datos del WMS GetFeatureInfo", e);
            throw new RuntimeException("Error al consultar el WMS", e);
        }
    }
}
