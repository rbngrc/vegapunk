package com.somacyl.vegapunk.application.proveedor;

import com.somacyl.vegapunk.application.proveedor.dto.ProveedorRequest;
import com.somacyl.vegapunk.application.proveedor.dto.ProveedorResponse;
import com.somacyl.vegapunk.domain.model.proveedor.Proveedor;
import com.somacyl.vegapunk.domain.port.out.ProveedorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProveedorApplicationService {

    private final ProveedorRepository proveedorRepository;

    @Transactional
    public ProveedorResponse registrarProveedor(ProveedorRequest request) {
        Proveedor proveedor = Proveedor.crearNuevo(
                request.getNombre(),
                request.getTipoDocumento(),
                request.getNumeroDocumento(),
                request.getDireccion(),
                request.getTelefono(),
                request.getEmail(),
                request.getPaisOrigen(),
                request.getRegionOrigen()
        );
        Proveedor guardado = proveedorRepository.guardar(proveedor);
        return mapToResponse(guardado);
    }

    @Transactional(readOnly = true)
    public Optional<ProveedorResponse> obtenerProveedorPorId(Long id) {
        return proveedorRepository.buscarPorId(id)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<ProveedorResponse> obtenerTodosLosProveedores() {
        return proveedorRepository.buscarTodas()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<ProveedorResponse> actualizarProveedor(Long id, ProveedorRequest request) {
        return proveedorRepository.buscarPorId(id)
                .map(proveedor -> {
                    proveedor.actualizarDatos(
                            request.getNombre(),
                            request.getTipoDocumento(),
                            request.getNumeroDocumento(),
                            request.getDireccion(),
                            request.getTelefono(),
                            request.getEmail(),
                            request.getPaisOrigen(),
                            request.getRegionOrigen()
                    );
                    if (!request.isActivo()) {
                        proveedor.desactivar();
                    }
                    Proveedor guardado = proveedorRepository.guardar(proveedor);
                    return mapToResponse(guardado);
                });
    }

    @Transactional
    public void eliminarProveedor(Long id) {
        proveedorRepository.eliminarPorId(id);
    }

    private ProveedorResponse mapToResponse(Proveedor proveedor) {
        return ProveedorResponse.builder()
                .id(proveedor.getId())
                .nombre(proveedor.getNombre())
                .tipoDocumento(proveedor.getTipoDocumento())
                .numeroDocumento(proveedor.getNumeroDocumento())
                .direccion(proveedor.getDireccion())
                .telefono(proveedor.getTelefono())
                .email(proveedor.getEmail())
                .paisOrigen(proveedor.getPaisOrigen())
                .regionOrigen(proveedor.getRegionOrigen())
                .activo(proveedor.isActivo())
                .build();
    }
}
