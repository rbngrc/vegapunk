package com.somacyl.vegapunk.application.personal;

import com.somacyl.vegapunk.application.personal.dto.PersonalAsignadoRequest;
import com.somacyl.vegapunk.application.personal.dto.PersonalAsignadoResponse;
import com.somacyl.vegapunk.domain.model.personal.PersonalAsignado;
import com.somacyl.vegapunk.domain.model.personal.PersonalAsignadoId;
import com.somacyl.vegapunk.domain.port.out.PersonalAsignadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PersonalAsignadoApplicationService {

    private final PersonalAsignadoRepository repository;

    @Transactional
    public PersonalAsignadoResponse crear(PersonalAsignadoRequest request) {
        PersonalAsignado personal = PersonalAsignado.crearNuevo(
                request.getParcelaId(), request.getNombre(), request.getRol(),
                request.getJornadas(), request.getCosteJornada(), request.getFecha()
        );
        repository.guardar(personal);
        return mapToResponse(personal);
    }

    @Transactional(readOnly = true)
    public List<PersonalAsignadoResponse> obtenerPorParcelaId(String parcelaId) {
        return repository.buscarPorParcelaId(parcelaId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public void eliminar(String id) {
        repository.eliminarPorId(PersonalAsignadoId.fromString(id));
    }

    private PersonalAsignadoResponse mapToResponse(PersonalAsignado personal) {
        return PersonalAsignadoResponse.builder()
                .id(personal.getId().getValue().toString())
                .parcelaId(personal.getParcelaId())
                .nombre(personal.getNombre())
                .rol(personal.getRol())
                .jornadas(personal.getJornadas())
                .costeJornada(personal.getCosteJornada())
                .fecha(personal.getFecha())
                .build();
    }
}
