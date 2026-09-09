package com.somacyl.vegapunk.application.parcela;

import com.somacyl.vegapunk.application.parcela.dto.ActualizarParcelaRequest;
import com.somacyl.vegapunk.application.parcela.dto.ImportarParcelaSigpacRequest;
import com.somacyl.vegapunk.application.parcela.dto.ParcelaResponse;
import com.somacyl.vegapunk.application.parcela.dto.RegistrarParcelaRequest;
import com.somacyl.vegapunk.application.parcela.mapper.ParcelaMapper;
import com.somacyl.vegapunk.domain.model.parcela.Geolocalizacion;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import com.somacyl.vegapunk.domain.port.out.ParcelaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.io.WKTWriter;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParcelaApplicationServiceTest {

    @Mock
    private ParcelaRepository parcelaRepository;

    private WKTReader wktReader;
    private WKTWriter wktWriter;
    private ParcelaApplicationService service;

    @BeforeEach
    void setUp() {
        wktReader = new WKTReader();
        wktWriter = new WKTWriter();
        service = new ParcelaApplicationService(parcelaRepository, wktReader, wktWriter);
    }

    @Test
    void registrarParcela_ConDatosValidos_GuardaYDevuelveResponse() {
        RegistrarParcelaRequest request = new RegistrarParcelaRequest();
        request.setNombre("Parcela Test");
        request.setWktGeolocalizacion("POINT (10 20)");

        ParcelaResponse response = service.registrarParcela(request);

        assertNotNull(response.getId());
        assertEquals("Parcela Test", response.getNombre());
        assertNotNull(response.getWktGeolocalizacion());
        verify(parcelaRepository).guardar(any(Parcela.class));
    }

    @Test
    void registrarParcela_WKTInvalido_LanzaExcepcion() {
        RegistrarParcelaRequest request = new RegistrarParcelaRequest();
        request.setNombre("Parcela Test");
        request.setWktGeolocalizacion("INVALID WKT");

        assertThrows(IllegalArgumentException.class, () ->
                service.registrarParcela(request)
        );
        verify(parcelaRepository, never()).guardar(any());
    }

    @Test
    void registrarParcela_SinGeolocalizacion_GuardaParcela() {
        RegistrarParcelaRequest request = new RegistrarParcelaRequest();
        request.setNombre("Parcela Test");

        ParcelaResponse response = service.registrarParcela(request);

        assertNotNull(response.getId());
        assertEquals("Parcela Test", response.getNombre());
        assertNull(response.getWktGeolocalizacion());
        verify(parcelaRepository).guardar(any(Parcela.class));
    }

    @Test
    void obtenerParcelaPorId_CuandoExiste_DevuelveResponse() {
        ParcelaId id = ParcelaId.generate();
        Parcela parcela = Parcela.reconstruir(id, "Existente", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        when(parcelaRepository.buscarPorId(id)).thenReturn(Optional.of(parcela));

        Optional<ParcelaResponse> result = service.obtenerParcelaPorId(id.getValue());

        assertTrue(result.isPresent());
        assertEquals("Existente", result.get().getNombre());
        assertEquals(id.getValue(), result.get().getId());
    }

    @Test
    void obtenerParcelaPorId_CuandoNoExiste_DevuelveVacio() {
        UUID uuid = UUID.randomUUID();
        when(parcelaRepository.buscarPorId(new ParcelaId(uuid))).thenReturn(Optional.empty());

        Optional<ParcelaResponse> result = service.obtenerParcelaPorId(uuid);

        assertFalse(result.isPresent());
    }

    @Test
    void obtenerTodasLasParcelas_DevuelvePagina() {
        Parcela parcela = Parcela.crearNueva("Test", null);
        Page<Parcela> page = new PageImpl<>(List.of(parcela));
        PageRequest pageRequest = PageRequest.of(0, 20);
        when(parcelaRepository.buscarTodas(pageRequest)).thenReturn(page);

        Page<ParcelaResponse> result = service.obtenerTodasLasParcelas(pageRequest);

        assertEquals(1, result.getTotalElements());
        assertEquals("Test", result.getContent().get(0).getNombre());
    }

    @Test
    void actualizarParcela_CuandoExiste_ActualizaYDevuelveResponse() {
        ParcelaId id = ParcelaId.generate();
        Parcela parcela = Parcela.reconstruir(id, "Original", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        when(parcelaRepository.buscarPorId(id)).thenReturn(Optional.of(parcela));

        ActualizarParcelaRequest request = new ActualizarParcelaRequest();
        request.setNombre("Actualizado");

        Optional<ParcelaResponse> result = service.actualizarParcela(id.getValue(), request);

        assertTrue(result.isPresent());
        assertEquals("Actualizado", result.get().getNombre());
        verify(parcelaRepository).guardar(parcela);
    }

    @Test
    void actualizarParcela_CuandoNoExiste_DevuelveVacio() {
        UUID uuid = UUID.randomUUID();
        when(parcelaRepository.buscarPorId(new ParcelaId(uuid))).thenReturn(Optional.empty());

        ActualizarParcelaRequest request = new ActualizarParcelaRequest();
        request.setNombre("Test");

        Optional<ParcelaResponse> result = service.actualizarParcela(uuid, request);

        assertFalse(result.isPresent());
        verify(parcelaRepository, never()).guardar(any());
    }

    @Test
    void eliminarParcela_CuandoExiste_DevuelveTrue() {
        ParcelaId id = ParcelaId.generate();
        Parcela parcela = Parcela.reconstruir(id, "Test", null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
        when(parcelaRepository.buscarPorId(id)).thenReturn(Optional.of(parcela));

        boolean result = service.eliminarParcela(id.getValue());

        assertTrue(result);
        verify(parcelaRepository).eliminarPorId(id);
    }

    @Test
    void eliminarParcela_CuandoNoExiste_DevuelveFalse() {
        UUID uuid = UUID.randomUUID();
        when(parcelaRepository.buscarPorId(new ParcelaId(uuid))).thenReturn(Optional.empty());

        boolean result = service.eliminarParcela(uuid);

        assertFalse(result);
        verify(parcelaRepository, never()).eliminarPorId(any());
    }

    @Test
    void buscarParcelasQueIntersectan_WKTValido_DevuelveLista() {
        Parcela parcela = Parcela.crearNueva("Test", null);
        when(parcelaRepository.buscarIntersectando(any(Geolocalizacion.class)))
                .thenReturn(List.of(parcela));

        List<ParcelaResponse> result = service.buscarParcelasQueIntersectan("POINT (10 20)");

        assertEquals(1, result.size());
        assertEquals("Test", result.get(0).getNombre());
    }

    @Test
    void buscarParcelasQueIntersectan_WKTInvalido_LanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () ->
                service.buscarParcelasQueIntersectan("INVALID")
        );
    }

    @Test
    void importarParcelaSigpac_ConNombre_UsaNombrePersonalizado() {
        String geoJson = """
                {"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,1],[0,0]]]}
                """;
        ImportarParcelaSigpacRequest request = new ImportarParcelaSigpacRequest();
        request.setNombre("Mi Parcela Personalizada");
        request.setGeometria(geoJson);
        request.setArea(10000.0);
        request.setReferenciaCatastral("12345A");
        request.setParcela("1");
        request.setRecinto("2");

        ParcelaResponse response = service.importarParcelaSigpac(request);

        assertEquals("Mi Parcela Personalizada", response.getNombre());
        verify(parcelaRepository).guardar(any(Parcela.class));
    }

    @Test
    void importarParcelaSigpac_SinNombre_GeneraNombreAutomatico() {
        String geoJson = """
                {"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,1],[0,0]]]}
                """;
        ImportarParcelaSigpacRequest request = new ImportarParcelaSigpacRequest();
        request.setNombre(null);
        request.setGeometria(geoJson);
        request.setArea(10000.0);
        request.setReferenciaCatastral("12345A");
        request.setParcela("5");
        request.setRecinto("3");

        ParcelaResponse response = service.importarParcelaSigpac(request);

        assertEquals("Parcela 5", response.getNombre());
        verify(parcelaRepository).guardar(any(Parcela.class));
    }

    @Test
    void importarParcelaSigpac_GeometriaNula_LanzaExcepcion() {
        ImportarParcelaSigpacRequest request = new ImportarParcelaSigpacRequest();
        request.setGeometria(null);

        assertThrows(IllegalArgumentException.class, () ->
                service.importarParcelaSigpac(request)
        );
        verify(parcelaRepository, never()).guardar(any());
    }
}
