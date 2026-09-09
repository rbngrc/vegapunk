package com.somacyl.vegapunk.domain.port.out;

public interface WmsClient {
    /**
     * Consulta una capa WMS mediante GetFeatureInfo para obtener datos espaciales (idealmente GeoJSON)
     * @param x Longitud (EPSG:4326)
     * @param y Latitud (EPSG:4326)
     * @return String en formato GeoJSON (si el servidor lo permite)
     */
    String getGeoJsonPorCoordenadas(double x, double y);
}
