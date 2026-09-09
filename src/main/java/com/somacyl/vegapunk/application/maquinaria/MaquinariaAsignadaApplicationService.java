package com.somacyl.vegapunk.application.maquinaria;

import com.somacyl.vegapunk.application.maquinaria.dto.MaquinariaAsignadaRequest;
import com.somacyl.vegapunk.application.maquinaria.dto.MaquinariaAsignadaResponse;
import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignada;
import com.somacyl.vegapunk.domain.model.maquinaria.MaquinariaAsignadaId;
import com.somacyl.vegapunk.domain.port.out.MaquinariaAsignadaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MaquinariaAsignadaApplicationService {

    private final MaquinariaAsignadaRepository repository;

    @Transactional
    public MaquinariaAsignadaResponse crear(MaquinariaAsignadaRequest request) {
        MaquinariaAsignada maquinaria = MaquinariaAsignada.crearNuevo(
                request.getParcelaId(), request.getNombre(), request.getTipo(),
                request.getHoras(), request.getCosteHora(), request.getFecha()
        );
        repository.guardar(maquinaria);
        return mapToResponse(maquinaria);
    }

    @Transactional(readOnly = true)
    public List<MaquinariaAsignadaResponse> obtenerPorParcelaId(String parcelaId) {
        return repository.buscarPorParcelaId(parcelaId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public void eliminar(String id) {
        repository.eliminarPorId(MaquinariaAsignadaId.fromString(id));
    }

    private MaquinariaAsignadaResponse mapToResponse(MaquinariaAsignada maquinaria) {
        return MaquinariaAsignadaResponse.builder()
                .id(maquinaria.getId().getValue().toString())
                .parcelaId(maquinaria.getParcelaId())
                .nombre(maquinaria.getNombre())
                .tipo(maquinaria.getTipo())
                .horas(maquinaria.getHoras())
                .costeHora(maquinaria.getCosteHora())
                .fecha(maquinaria.getFecha())
                .build();
    }
}
