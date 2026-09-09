package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.somacyl.vegapunk.application.parcela.ParcelaApplicationService;
import com.somacyl.vegapunk.application.parcela.dto.ActualizarParcelaRequest;
import com.somacyl.vegapunk.application.parcela.dto.ParcelaResponse;
import com.somacyl.vegapunk.application.parcela.dto.RegistrarParcelaRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ParcelaController.class)
class ParcelaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ParcelaApplicationService parcelaService;

    private ParcelaResponse createResponse(UUID id, String nombre) {
        return ParcelaResponse.builder()
                .id(id)
                .nombre(nombre)
                .wktGeolocalizacion(null)
                .fechaCreacion(OffsetDateTime.now())
                .fechaActualizacion(OffsetDateTime.now())
                .build();
    }

    @Test
    void registrarParcela_ConDatosValidos_Devuelve201() throws Exception {
        UUID id = UUID.randomUUID();
        ParcelaResponse response = createResponse(id, "Nueva Parcela");
        when(parcelaService.registrarParcela(any(RegistrarParcelaRequest.class))).thenReturn(response);

        RegistrarParcelaRequest request = new RegistrarParcelaRequest();
        request.setNombre("Nueva Parcela");
        String body = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/v1/parcelas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.nombre").value("Nueva Parcela"));
    }

    @Test
    void obtenerParcelaPorId_CuandoExiste_Devuelve200() throws Exception {
        UUID id = UUID.randomUUID();
        ParcelaResponse response = createResponse(id, "Mi Parcela");
        when(parcelaService.obtenerParcelaPorId(id)).thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/parcelas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Mi Parcela"));
    }

    @Test
    void obtenerParcelaPorId_CuandoNoExiste_Devuelve404() throws Exception {
        UUID id = UUID.randomUUID();
        when(parcelaService.obtenerParcelaPorId(id)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/parcelas/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void obtenerTodasLasParcelas_Devuelve200() throws Exception {
        UUID id = UUID.randomUUID();
        ParcelaResponse response = createResponse(id, "Parcela 1");
        Page<ParcelaResponse> page = new PageImpl<>(List.of(response));
        when(parcelaService.obtenerTodasLasParcelas(any(PageRequest.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/parcelas")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nombre").value("Parcela 1"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void actualizarParcela_CuandoExiste_Devuelve200() throws Exception {
        UUID id = UUID.randomUUID();
        ParcelaResponse response = createResponse(id, "Actualizada");
        when(parcelaService.actualizarParcela(any(UUID.class), any(ActualizarParcelaRequest.class)))
                .thenReturn(Optional.of(response));

        ActualizarParcelaRequest request = new ActualizarParcelaRequest();
        request.setNombre("Actualizada");
        String body = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/v1/parcelas/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Actualizada"));
    }

    @Test
    void actualizarParcela_CuandoNoExiste_Devuelve404() throws Exception {
        UUID id = UUID.randomUUID();
        when(parcelaService.actualizarParcela(any(UUID.class), any(ActualizarParcelaRequest.class)))
                .thenReturn(Optional.empty());

        ActualizarParcelaRequest request = new ActualizarParcelaRequest();
        request.setNombre("No Importa");
        String body = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/v1/parcelas/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminarParcela_CuandoExiste_Devuelve204() throws Exception {
        UUID id = UUID.randomUUID();
        when(parcelaService.eliminarParcela(id)).thenReturn(true);

        mockMvc.perform(delete("/api/v1/parcelas/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void eliminarParcela_CuandoNoExiste_Devuelve404() throws Exception {
        UUID id = UUID.randomUUID();
        when(parcelaService.eliminarParcela(id)).thenReturn(false);

        mockMvc.perform(delete("/api/v1/parcelas/{id}", id))
                .andExpect(status().isNotFound());
    }
}
