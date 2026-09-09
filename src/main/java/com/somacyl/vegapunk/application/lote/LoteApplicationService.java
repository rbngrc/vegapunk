package com.somacyl.vegapunk.application.lote;

import com.somacyl.vegapunk.application.lote.dto.LoteRequest;
import com.somacyl.vegapunk.application.lote.dto.LoteResponse;
import com.somacyl.vegapunk.domain.model.lote.Lote;
import com.somacyl.vegapunk.domain.port.out.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LoteApplicationService {

    private final LoteRepository loteRepository;

    @Transactional
    public LoteResponse crearLote(LoteRequest request) {
        Lote lote = Lote.crearNuevo(
                request.getParcelaId(),
                request.getNombre(),
                request.getEspecie(),
                request.getSuperficieHectareas(),
                request.getFechaPlantacion()
        );
        loteRepository.guardar(lote);
        return mapToResponse(lote);
    }

    @Transactional(readOnly = true)
    public Optional<LoteResponse> obtenerLotePorId(UUID id) {
        return loteRepository.buscarPorId(id)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<LoteResponse> obtenerLotesPorParcelaId(UUID parcelaId) {
        return loteRepository.buscarPorParcelaId(parcelaId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LoteResponse> obtenerTodosLosLotes() {
        return loteRepository.buscarTodas()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<LoteResponse> actualizarLote(UUID id, LoteRequest request) {
        return loteRepository.buscarPorId(id)
                .map(lote -> {
                    lote.actualizarDatos(
                            request.getNombre(),
                            request.getEspecie(),
                            request.getSuperficieHectareas(),
                            request.getFechaPlantacion()
                    );
                    loteRepository.guardar(lote);
                    return mapToResponse(lote);
                });
    }

    @Transactional
    public void eliminarLote(UUID id) {
        loteRepository.eliminarPorId(id);
    }

    private LoteResponse mapToResponse(Lote lote) {
        return LoteResponse.builder()
                .id(lote.getId())
                .parcelaId(lote.getParcelaId())
                .nombre(lote.getNombre())
                .especie(lote.getEspecie())
                .superficieHectareas(lote.getSuperficieHectareas())
                .fechaPlantacion(lote.getFechaPlantacion())
                .build();
    }
}
