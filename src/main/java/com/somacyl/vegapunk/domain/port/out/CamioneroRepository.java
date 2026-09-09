package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.camionero.Camionero;
import com.somacyl.vegapunk.domain.model.camionero.CamioneroDni;

import java.util.List;
import java.util.Optional;

public interface CamioneroRepository {

    void guardar(Camionero camionero);

    Optional<Camionero> buscarPorDni(CamioneroDni dni);

    List<Camionero> buscarTodas();

    void eliminarPorDni(CamioneroDni dni);
}
