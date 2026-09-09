package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.proveedor.Proveedor;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepository {
    Proveedor guardar(Proveedor proveedor);
    Optional<Proveedor> buscarPorId(Long id);
    List<Proveedor> buscarTodas();
    void eliminarPorId(Long id);
}
