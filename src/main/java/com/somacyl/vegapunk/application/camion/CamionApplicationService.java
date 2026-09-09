package com.somacyl.vegapunk.application.camion;

import com.somacyl.vegapunk.application.camion.dto.CamionRequest;
import com.somacyl.vegapunk.application.camion.dto.CamionResponse;
import com.somacyl.vegapunk.domain.model.camion.Camion;
import com.somacyl.vegapunk.domain.model.camion.CamionMatricula;
import com.somacyl.vegapunk.domain.port.out.CamionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CamionApplicationService {

    private final CamionRepository camionRepository;

    @Transactional
    public CamionResponse registrarCamion(CamionRequest request) {
        Camion camion = Camion.crearNuevo(
                request.getMatricula(),
                request.getMarca(),
                request.getModelo(),
                request.getCapacidadToneladas(),
                request.getTara()
        );
        camionRepository.guardar(camion);
        return mapToResponse(camion);
    }

    @Transactional(readOnly = true)
    public Optional<CamionResponse> obtenerCamionPorMatricula(String matricula) {
        return camionRepository.buscarPorMatricula(new CamionMatricula(matricula))
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<CamionResponse> obtenerTodosLosCamiones() {
        return camionRepository.buscarTodas()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<CamionResponse> actualizarCamion(String matricula, CamionRequest request) {
        return camionRepository.buscarPorMatricula(new CamionMatricula(matricula))
                .map(camion -> {
                    camion.actualizarDatos(
                            request.getMarca(),
                            request.getModelo(),
                            request.getCapacidadToneladas(),
                            request.getTara()
                    );
                    camionRepository.guardar(camion);
                    return mapToResponse(camion);
                });
    }

    private CamionResponse mapToResponse(Camion camion) {
        return CamionResponse.builder()
                .matricula(camion.getMatricula().getValue())
                .marca(camion.getMarca())
                .modelo(camion.getModelo())
                .capacidadToneladas(camion.getCapacidadToneladas())
                .tara(camion.getTara())
                .activo(camion.isActivo())
                .build();
    }
}
