package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.camion.Camion;
import com.somacyl.vegapunk.domain.model.camion.CamionMatricula;

import java.util.List;
import java.util.Optional;

public interface CamionRepository {

    void guardar(Camion camion);

    Optional<Camion> buscarPorMatricula(CamionMatricula matricula);

    List<Camion> buscarTodas();

    void eliminarPorMatricula(CamionMatricula matricula);
}
