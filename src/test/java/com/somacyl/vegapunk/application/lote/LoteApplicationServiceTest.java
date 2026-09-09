package com.somacyl.vegapunk.application.lote;

import com.somacyl.vegapunk.application.lote.dto.LoteRequest;
import com.somacyl.vegapunk.application.lote.dto.LoteResponse;
import com.somacyl.vegapunk.domain.model.lote.Lote;
import com.somacyl.vegapunk.domain.port.out.LoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoteApplicationServiceTest {

    @Mock
    private LoteRepository loteRepository;

    private LoteApplicationService service;

    @BeforeEach
    void setUp() {
        service = new LoteApplicationService(loteRepository);
    }

    @Test
    void crearLote_ConDatosValidos_GuardaYDevuelveResponse() {
        UUID parcelaId = UUID.randomUUID();
        LoteRequest request = new LoteRequest();
        request.setParcelaId(parcelaId);
        request.setNombre("Lote Test");
        request.setEspecie("Roble");
        request.setSuperficieHectareas(2.5);
        request.setFechaPlantacion(LocalDate.of(2024, 3, 15));

        LoteResponse response = service.crearLote(request);

        assertNotNull(response.getId());
        assertEquals(parcelaId, response.getParcelaId());
        assertEquals("Lote Test", response.getNombre());
        assertEquals("Roble", response.getEspecie());
        assertEquals(2.5, response.getSuperficieHectareas());
        assertEquals(LocalDate.of(2024, 3, 15), response.getFechaPlantacion());
        verify(loteRepository).guardar(any(Lote.class));
    }

    @Test
    void crearLote_NombreNulo_LanzaExcepcion() {
        LoteRequest request = new LoteRequest();
        request.setParcelaId(UUID.randomUUID());
        request.setNombre(null);

        assertThrows(IllegalArgumentException.class, () ->
                service.crearLote(request)
        );
        verify(loteRepository, never()).guardar(any());
    }

    @Test
    void obtenerLotePorId_CuandoExiste_DevuelveResponse() {
        UUID id = UUID.randomUUID();
        Lote lote = Lote.reconstruir(id, UUID.randomUUID(), "Existente", null, null, null);
        when(loteRepository.buscarPorId(id)).thenReturn(Optional.of(lote));

        Optional<LoteResponse> result = service.obtenerLotePorId(id);

        assertTrue(result.isPresent());
        assertEquals("Existente", result.get().getNombre());
        assertEquals(id, result.get().getId());
    }

    @Test
    void obtenerLotePorId_CuandoNoExiste_DevuelveVacio() {
        UUID id = UUID.randomUUID();
        when(loteRepository.buscarPorId(id)).thenReturn(Optional.empty());

        Optional<LoteResponse> result = service.obtenerLotePorId(id);

        assertFalse(result.isPresent());
    }

    @Test
    void obtenerLotesPorParcelaId_DevuelveLista() {
        UUID parcelaId = UUID.randomUUID();
        Lote lote = Lote.crearNuevo(parcelaId, "Test", null, null, null);
        when(loteRepository.buscarPorParcelaId(parcelaId)).thenReturn(List.of(lote));

        List<LoteResponse> result = service.obtenerLotesPorParcelaId(parcelaId);

        assertEquals(1, result.size());
        assertEquals("Test", result.get(0).getNombre());
    }

    @Test
    void obtenerTodosLosLotes_DevuelveLista() {
        Lote lote = Lote.crearNuevo(UUID.randomUUID(), "Test", null, null, null);
        when(loteRepository.buscarTodas()).thenReturn(List.of(lote));

        List<LoteResponse> result = service.obtenerTodosLosLotes();

        assertEquals(1, result.size());
        assertEquals("Test", result.get(0).getNombre());
    }

    @Test
    void actualizarLote_CuandoExiste_ActualizaYDevuelveResponse() {
        UUID id = UUID.randomUUID();
        Lote lote = Lote.reconstruir(id, UUID.randomUUID(), "Original", "Roble", 2.0, LocalDate.of(2024, 1, 1));
        when(loteRepository.buscarPorId(id)).thenReturn(Optional.of(lote));

        LoteRequest request = new LoteRequest();
        request.setParcelaId(UUID.randomUUID());
        request.setNombre("Actualizado");
        request.setEspecie("Haya");
        request.setSuperficieHectareas(3.5);
        request.setFechaPlantacion(LocalDate.of(2024, 6, 15));

        Optional<LoteResponse> result = service.actualizarLote(id, request);

        assertTrue(result.isPresent());
        assertEquals("Actualizado", result.get().getNombre());
        assertEquals("Haya", result.get().getEspecie());
        assertEquals(3.5, result.get().getSuperficieHectareas());
        assertEquals(LocalDate.of(2024, 6, 15), result.get().getFechaPlantacion());
        verify(loteRepository).guardar(lote);
    }

    @Test
    void actualizarLote_CuandoNoExiste_DevuelveVacio() {
        UUID id = UUID.randomUUID();
        when(loteRepository.buscarPorId(id)).thenReturn(Optional.empty());

        LoteRequest request = new LoteRequest();
        request.setParcelaId(UUID.randomUUID());
        request.setNombre("Test");

        Optional<LoteResponse> result = service.actualizarLote(id, request);

        assertFalse(result.isPresent());
        verify(loteRepository, never()).guardar(any());
    }

    @Test
    void eliminarLote_EliminaSinErrores() {
        UUID id = UUID.randomUUID();
        service.eliminarLote(id);
        verify(loteRepository).eliminarPorId(id);
    }
}
