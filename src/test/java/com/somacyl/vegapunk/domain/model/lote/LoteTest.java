package com.somacyl.vegapunk.domain.model.lote;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LoteTest {

    @Test
    void crearNuevo_ConDatosValidos_DevuelveLote() {
        UUID parcelaId = UUID.randomUUID();
        Lote lote = Lote.crearNuevo(parcelaId, "Lote Test", "Roble", 2.5, LocalDate.of(2024, 3, 15));

        assertNotNull(lote.getId());
        assertEquals(parcelaId, lote.getParcelaId());
        assertEquals("Lote Test", lote.getNombre());
        assertEquals("Roble", lote.getEspecie());
        assertEquals(2.5, lote.getSuperficieHectareas());
        assertEquals(LocalDate.of(2024, 3, 15), lote.getFechaPlantacion());
    }

    @Test
    void crearNuevo_NombreNulo_LanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () ->
                Lote.crearNuevo(UUID.randomUUID(), null, null, null, null)
        );
    }

    @Test
    void crearNuevo_NombreVacio_LanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () ->
                Lote.crearNuevo(UUID.randomUUID(), "   ", null, null, null)
        );
    }

    @Test
    void reconstruir_ConDatos_DevuelveLoteConMismoId() {
        UUID id = UUID.randomUUID();
        UUID parcelaId = UUID.randomUUID();
        Lote lote = Lote.reconstruir(id, parcelaId, "Reconstruido", "Haya", 1.5, LocalDate.of(2023, 6, 1));

        assertEquals(id, lote.getId());
        assertEquals(parcelaId, lote.getParcelaId());
        assertEquals("Reconstruido", lote.getNombre());
        assertEquals("Haya", lote.getEspecie());
        assertEquals(1.5, lote.getSuperficieHectareas());
        assertEquals(LocalDate.of(2023, 6, 1), lote.getFechaPlantacion());
    }

    @Test
    void actualizarDatos_ConValoresValidos_ActualizaCampos() {
        Lote lote = Lote.crearNuevo(UUID.randomUUID(), "Original", "Roble", 2.0, LocalDate.of(2024, 1, 1));

        lote.actualizarDatos("Modificado", "Haya", 3.5, LocalDate.of(2024, 6, 15));

        assertEquals("Modificado", lote.getNombre());
        assertEquals("Haya", lote.getEspecie());
        assertEquals(3.5, lote.getSuperficieHectareas());
        assertEquals(LocalDate.of(2024, 6, 15), lote.getFechaPlantacion());
    }

    @Test
    void actualizarDatos_NombreNulo_LanzaExcepcion() {
        Lote lote = Lote.crearNuevo(UUID.randomUUID(), "Original", null, null, null);

        assertThrows(IllegalArgumentException.class, () ->
                lote.actualizarDatos(null, null, null, null)
        );
    }

    @Test
    void actualizarDatos_NombreVacio_LanzaExcepcion() {
        Lote lote = Lote.crearNuevo(UUID.randomUUID(), "Original", null, null, null);

        assertThrows(IllegalArgumentException.class, () ->
                lote.actualizarDatos("  ", null, null, null)
        );
    }

    @Test
    void equals_MismaInstancia_DevuelveTrue() {
        Lote lote = Lote.crearNuevo(UUID.randomUUID(), "Test", null, null, null);
        assertEquals(lote, lote);
    }

    @Test
    void equals_MismoId_DevuelveTrue() {
        UUID id = UUID.randomUUID();
        Lote l1 = Lote.reconstruir(id, UUID.randomUUID(), "A", null, null, null);
        Lote l2 = Lote.reconstruir(id, UUID.randomUUID(), "B", null, null, null);
        assertEquals(l1, l2);
    }

    @Test
    void hashCode_ConsistenteConEquals() {
        UUID id = UUID.randomUUID();
        Lote l1 = Lote.reconstruir(id, UUID.randomUUID(), "A", null, null, null);
        Lote l2 = Lote.reconstruir(id, UUID.randomUUID(), "B", null, null, null);
        assertEquals(l1.hashCode(), l2.hashCode());
    }
}
