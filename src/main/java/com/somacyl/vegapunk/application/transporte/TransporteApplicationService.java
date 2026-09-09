package com.somacyl.vegapunk.application.transporte;

import com.somacyl.vegapunk.application.transporte.dto.TransporteRequest;
import com.somacyl.vegapunk.application.transporte.dto.TransporteResponse;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import com.somacyl.vegapunk.domain.model.transporte.Transporte;
import com.somacyl.vegapunk.domain.port.out.CentroRepository;
import com.somacyl.vegapunk.domain.port.out.ParcelaRepository;
import com.somacyl.vegapunk.domain.port.out.TransporteRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransporteApplicationService {

    private final TransporteRepository transporteRepository;
    private final CentroRepository centroRepository;
    private final ParcelaRepository parcelaRepository;
    private final WKTWriter wktWriter;

    @Transactional
    public TransporteResponse registrarTransporte(TransporteRequest request) {
        String destino = request.getDestino();
        Long centroId = request.getCentroId();

        if (centroId != null && (destino == null || destino.isBlank())) {
            destino = centroRepository.buscarPorId(centroId)
                    .map(c -> c.getNombre())
                    .orElse(null);
        }

        Transporte transporte = Transporte.crearNuevo(
                request.getParcelaId(),
                request.getCamionMatricula(),
                request.getCamioneroDni(),
                request.getFechaCarga(),
                request.getToneladasCargadas(),
                request.getTipoMadera(),
                destino,
                centroId
        );

        if (request.getParcelaReferenciaCatastral() != null && !request.getParcelaReferenciaCatastral().isBlank()) {
            actualizarRcDeParcela(request.getParcelaId(), request.getParcelaReferenciaCatastral());
        }

        evaluarCumplimientoEudr(transporte);

        transporteRepository.guardar(transporte);
        return mapToResponse(transporte);
    }

    private void actualizarRcDeParcela(String parcelaIdStr, String rc) {
        try {
            ParcelaId pid = ParcelaId.fromString(parcelaIdStr);
            parcelaRepository.buscarPorId(pid).ifPresent(p -> {
                p.actualizarReferenciaCatastral(rc);
                parcelaRepository.guardar(p);
            });
        } catch (IllegalArgumentException e) {
            // ID no válido, ignorar
        }
    }

    private void evaluarCumplimientoEudr(Transporte transporte) {
        try {
            ParcelaId parcelaId = ParcelaId.fromString(transporte.getParcelaId());
            parcelaRepository.buscarPorId(parcelaId).ifPresent(parcela -> {
                boolean tieneGeolocalizacion = parcela.getGeolocalizacion() != null;
                boolean tieneReferenciaCatastral = parcela.getReferenciaCatastral() != null
                        && !parcela.getReferenciaCatastral().isBlank();
                if (tieneGeolocalizacion && tieneReferenciaCatastral) {
                    transporte.marcarComoCumplido();
                }
            });
        } catch (IllegalArgumentException e) {
            // Si el ID no es un UUID válido, simplemente no se evalúa el cumplimiento
        }
    }

    @Transactional
    public Optional<TransporteResponse> actualizarTransporte(Long id, TransporteRequest request) {
        return transporteRepository.buscarPorId(id)
                .map(transporte -> {
                    String destino = request.getDestino();
                    Long centroId = request.getCentroId();
                    if (centroId != null && (destino == null || destino.isBlank())) {
                        destino = centroRepository.buscarPorId(centroId)
                                .map(c -> c.getNombre())
                                .orElse(null);
                    }

                    if (request.getParcelaReferenciaCatastral() != null && !request.getParcelaReferenciaCatastral().isBlank()) {
                        actualizarRcDeParcela(request.getParcelaId(), request.getParcelaReferenciaCatastral());
                    }

                    transporte.actualizarDatos(
                            request.getCamionMatricula(),
                            request.getCamioneroDni(),
                            request.getFechaCarga(),
                            request.getToneladasCargadas(),
                            request.getTipoMadera(),
                            destino,
                            centroId
                    );

                    evaluarCumplimientoEudr(transporte);
                    transporteRepository.guardar(transporte);
                    return mapToResponse(transporte);
                });
    }

    @Transactional
    public void recalcularCumplimientoEudrParaParcela(String parcelaId) {
        List<Transporte> transportes = transporteRepository.buscarPorParcelaId(parcelaId);
        for (Transporte t : transportes) {
            t.marcarComoNoCumplido();
            evaluarCumplimientoEudr(t);
            transporteRepository.guardar(t);
        }
    }

    @Transactional
    public void eliminarTransporte(Long id) {
        transporteRepository.eliminarPorId(id);
    }

    @Transactional(readOnly = true)
    public Optional<TransporteResponse> obtenerTransportePorId(Long id) {
        return transporteRepository.buscarPorId(id)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<TransporteResponse> obtenerTodosLosTransportes() {
        return transporteRepository.buscarTodas()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private TransporteResponse mapToResponse(Transporte transporte) {
        String centroNombre = null;
        if (transporte.getCentroId() != null) {
            centroNombre = centroRepository.buscarPorId(transporte.getCentroId())
                    .map(c -> c.getNombre())
                    .orElse(null);
        }

        boolean tieneGeo = false;
        boolean tieneRc = false;
        String parcelaRc = null;
        String parcelaWkt = null;
        try {
            ParcelaId parcelaId = ParcelaId.fromString(transporte.getParcelaId());
            var optParcela = parcelaRepository.buscarPorId(parcelaId);
            if (optParcela.isPresent()) {
                var p = optParcela.get();
                tieneGeo = p.getGeolocalizacion() != null;
                if (tieneGeo) {
                    try {
                        parcelaWkt = wktWriter.write(p.getGeolocalizacion().getGeometry());
                    } catch (Exception ignored) {
                    }
                }
                tieneRc = p.getReferenciaCatastral() != null && !p.getReferenciaCatastral().isBlank();
                if (tieneRc) {
                    parcelaRc = p.getReferenciaCatastral();
                }
            }
        } catch (Exception e) {
            // parcelaId no es UUID válido o la parcela no se encuentra
        }

        List<String> razones = new java.util.ArrayList<>();
        if (!tieneGeo) razones.add("Geolocalización de la parcela no disponible");
        if (!tieneRc) razones.add("Referencia catastral de la parcela no disponible");

        return TransporteResponse.builder()
                .id(transporte.getId())
                .parcelaId(transporte.getParcelaId())
                .camionMatricula(transporte.getCamionMatricula())
                .camioneroDni(transporte.getCamioneroDni())
                .fechaCarga(transporte.getFechaCarga())
                .toneladasCargadas(transporte.getToneladasCargadas())
                .tipoMadera(transporte.getTipoMadera())
                .destino(transporte.getDestino())
                .centroId(transporte.getCentroId())
                .centroNombre(centroNombre)
                .eudrCumplimiento(transporte.isEudrCumplimiento())
                .eudrGeolocalizacionOk(tieneGeo)
                .eudrReferenciaCatastralOk(tieneRc)
                .parcelaReferenciaCatastral(parcelaRc)
                .parcelaWktGeolocalizacion(parcelaWkt)
                .codigoTrazabilidad(transporte.getCodigoTrazabilidad())
                .razonesIncumplimiento(razones)
                .build();
    }
}
