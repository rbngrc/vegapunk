package com.somacyl.vegapunk.application.camionero;

import com.somacyl.vegapunk.application.camionero.dto.CamioneroRequest;
import com.somacyl.vegapunk.application.camionero.dto.CamioneroResponse;
import com.somacyl.vegapunk.domain.model.camionero.Camionero;
import com.somacyl.vegapunk.domain.model.camionero.CamioneroDni;
import com.somacyl.vegapunk.domain.port.out.CamioneroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CamioneroApplicationService {

    private final CamioneroRepository camioneroRepository;

    @Transactional
    public CamioneroResponse registrarCamionero(CamioneroRequest request) {
        Camionero camionero = Camionero.crearNuevo(
                request.getDni(),
                request.getNombre(),
                request.getApellidos(),
                request.getTelefono(),
                request.getEmail(),
                request.getNumeroCarnet()
        );
        camioneroRepository.guardar(camionero);
        return mapToResponse(camionero);
    }

    @Transactional(readOnly = true)
    public Optional<CamioneroResponse> obtenerCamioneroPorDni(String dni) {
        return camioneroRepository.buscarPorDni(new CamioneroDni(dni))
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<CamioneroResponse> obtenerTodosLosCamioneros() {
        return camioneroRepository.buscarTodas()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<CamioneroResponse> actualizarCamionero(String dni, CamioneroRequest request) {
        return camioneroRepository.buscarPorDni(new CamioneroDni(dni))
                .map(camionero -> {
                    camionero.actualizarDatos(
                            request.getNombre(),
                            request.getApellidos(),
                            request.getTelefono(),
                            request.getEmail(),
                            request.getNumeroCarnet()
                    );
                    camioneroRepository.guardar(camionero);
                    return mapToResponse(camionero);
                });
    }

    private CamioneroResponse mapToResponse(Camionero camionero) {
        return CamioneroResponse.builder()
                .dni(camionero.getDni().getValue())
                .nombre(camionero.getNombre())
                .apellidos(camionero.getApellidos())
                .telefono(camionero.getTelefono())
                .email(camionero.getEmail())
                .numeroCarnet(camionero.getNumeroCarnet())
                .activo(camionero.isActivo())
                .build();
    }
}
