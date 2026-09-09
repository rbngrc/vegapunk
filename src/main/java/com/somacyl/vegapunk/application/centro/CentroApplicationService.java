package com.somacyl.vegapunk.application.centro;

import com.somacyl.vegapunk.application.centro.dto.CentroRequest;
import com.somacyl.vegapunk.application.centro.dto.CentroResponse;
import com.somacyl.vegapunk.domain.model.centro.Centro;
import com.somacyl.vegapunk.domain.port.out.CentroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CentroApplicationService {

    private final CentroRepository centroRepository;

    @Transactional
    public CentroResponse registrarCentro(CentroRequest request) {
        Centro centro = Centro.crearNuevo(
                request.getNombre(),
                request.getDireccion(),
                request.getTipo(),
                request.getLatitud(),
                request.getLongitud()
        );
        centroRepository.guardar(centro);
        return mapToResponse(centro);
    }

    @Transactional(readOnly = true)
    public Optional<CentroResponse> obtenerCentroPorId(Long id) {
        return centroRepository.buscarPorId(id)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<CentroResponse> obtenerTodosLosCentros() {
        return centroRepository.buscarTodas()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<CentroResponse> actualizarCentro(Long id, CentroRequest request) {
        return centroRepository.buscarPorId(id)
                .map(centro -> {
                    centro.actualizarDatos(
                            request.getNombre(),
                            request.getDireccion(),
                            request.getTipo(),
                            request.getLatitud(),
                            request.getLongitud()
                    );
                    centroRepository.guardar(centro);
                    return mapToResponse(centro);
                });
    }

    @Transactional
    public boolean eliminarCentro(Long id) {
        Optional<Centro> centroOpt = centroRepository.buscarPorId(id);
        if (centroOpt.isPresent()) {
            centroRepository.eliminarPorId(id);
            return true;
        }
        return false;
    }

    private CentroResponse mapToResponse(Centro centro) {
        return CentroResponse.builder()
                .id(centro.getId())
                .nombre(centro.getNombre())
                .direccion(centro.getDireccion())
                .tipo(centro.getTipo())
                .latitud(centro.getLatitud())
                .longitud(centro.getLongitud())
                .activo(centro.isActivo())
                .build();
    }
}
