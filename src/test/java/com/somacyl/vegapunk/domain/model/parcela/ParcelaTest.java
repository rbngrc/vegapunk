package com.somacyl.vegapunk.domain.model.parcela;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;

import static org.junit.jupiter.api.Assertions.*;

class ParcelaTest {

    private final GeometryFactory gf = new GeometryFactory();

    @Test
    void crearNueva_ConNombreValido_DevuelveParcela() {
        Parcela parcela = Parcela.crearNueva("Parcela Test", null);
        assertNotNull(parcela.getId());
        assertNotNull(parcela.getId().getValue());
        assertEquals("Parcela Test", parcela.getNombre());
    }

    @Test
    void crearNueva_NombreNulo_LanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () ->
                Parcela.crearNueva(null, null)
        );
    }

    @Test
    void crearNueva_NombreVacio_LanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () ->
                Parcela.crearNueva("   ", null)
        );
    }

    @Test
    void importarDeCatastro_ConDatosValidos_DevuelveParcela() {
        Point punto = gf.createPoint(new Coordinate(10, 20));
        Geolocalizacion geo = new Geolocalizacion(punto);

        Parcela parcela = Parcela.importarDeCatastro("12345A", 5000.0, geo);

        assertEquals("12345A", parcela.getReferenciaCatastral());
        assertEquals(5000.0, parcela.getAreaMetrosCuadrados());
        assertNotNull(parcela.getGeolocalizacion());
        assertEquals("12345A", parcela.getNombre());
    }

    @Test
    void importarDeCatastro_ReferenciaNula_LanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () ->
                Parcela.importarDeCatastro(null, 1000.0, null)
        );
    }

    @Test
    void reconstruir_ConDatos_DevuelveParcelaConMismoId() {
        ParcelaId id = ParcelaId.generate();
        Parcela parcela = Parcela.reconstruir(id, "Reconstruida", null, "ref", 100.0,
                "Valladolid", "Valladolid",
                null, null, null, null, null, null, null, null, null, null);

        assertEquals(id, parcela.getId());
        assertEquals("Reconstruida", parcela.getNombre());
        assertEquals("ref", parcela.getReferenciaCatastral());
        assertEquals(100.0, parcela.getAreaMetrosCuadrados());
        assertEquals("Valladolid", parcela.getMunicipio());
        assertEquals("Valladolid", parcela.getProvincia());
    }

    @Test
    void areaMetrosCuadrados_Negativa_LanzaExcepcion() {
        ParcelaId id = ParcelaId.generate();
        assertThrows(IllegalArgumentException.class, () ->
                Parcela.reconstruir(id, "Test", null, null, -1.0,
                        null, null, null, null, null, null, null, null, null, null, null, null)
        );
    }

    @Test
    void cambiarNombre_NuevoNombreValido_ActualizaNombre() {
        Parcela parcela = Parcela.crearNueva("Original", null);
        parcela.cambiarNombre("Modificado");
        assertEquals("Modificado", parcela.getNombre());
    }

    @Test
    void cambiarNombre_NombreVacio_LanzaExcepcion() {
        Parcela parcela = Parcela.crearNueva("Original", null);
        assertThrows(IllegalArgumentException.class, () ->
                parcela.cambiarNombre("")
        );
    }

    @Test
    void actualizarGeolocalizacion_CuandoEsNula_EstableceGeolocalizacion() {
        Parcela parcela = Parcela.crearNueva("Test", null);
        Point punto = gf.createPoint(new Coordinate(10, 20));
        Geolocalizacion geo = new Geolocalizacion(punto);

        parcela.actualizarGeolocalizacion(geo);

        assertNotNull(parcela.getGeolocalizacion());
        assertEquals(punto, parcela.getGeolocalizacion().getGeometry());
    }

    @Test
    void actualizarGeolocalizacion_CuandoYaTiene_LanzaExcepcion() {
        Point punto = gf.createPoint(new Coordinate(10, 20));
        Geolocalizacion geo = new Geolocalizacion(punto);
        Parcela parcela = Parcela.crearNueva("Test", geo);

        Point otroPunto = gf.createPoint(new Coordinate(30, 40));
        Geolocalizacion otraGeo = new Geolocalizacion(otroPunto);

        assertThrows(IllegalStateException.class, () ->
                parcela.actualizarGeolocalizacion(otraGeo)
        );
    }

    @Test
    void equals_MismaInstancia_DevuelveTrue() {
        Parcela parcela = Parcela.crearNueva("Test", null);
        assertEquals(parcela, parcela);
    }

    @Test
    void equals_MismoId_DevuelveTrue() {
        ParcelaId id = ParcelaId.generate();
        Parcela p1 = Parcela.reconstruir(id, "A", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        Parcela p2 = Parcela.reconstruir(id, "B", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        assertEquals(p1, p2);
    }

    @Test
    void hashCode_ConsistenteConEquals() {
        ParcelaId id = ParcelaId.generate();
        Parcela p1 = Parcela.reconstruir(id, "A", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        Parcela p2 = Parcela.reconstruir(id, "B", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        assertEquals(p1.hashCode(), p2.hashCode());
    }
}
