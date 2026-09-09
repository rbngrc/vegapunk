package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import com.somacyl.vegapunk.domain.model.proveedor.Proveedor;
import org.springframework.stereotype.Component;

@Component
public class ProveedorMapper {

    public ProveedorDbo toDbo(Proveedor proveedor) {
        if (proveedor == null) return null;
        ProveedorDbo dbo = new ProveedorDbo();
        dbo.setId(proveedor.getId());
        dbo.setNombre(proveedor.getNombre());
        dbo.setTipoDocumento(proveedor.getTipoDocumento());
        dbo.setNumeroDocumento(proveedor.getNumeroDocumento());
        dbo.setDireccion(proveedor.getDireccion());
        dbo.setTelefono(proveedor.getTelefono());
        dbo.setEmail(proveedor.getEmail());
        dbo.setPaisOrigen(proveedor.getPaisOrigen());
        dbo.setRegionOrigen(proveedor.getRegionOrigen());
        dbo.setActivo(proveedor.isActivo());
        return dbo;
    }

    public Proveedor toDomain(ProveedorDbo dbo) {
        if (dbo == null) return null;
        return Proveedor.reconstruir(
                dbo.getId(),
                dbo.getNombre(),
                dbo.getTipoDocumento(),
                dbo.getNumeroDocumento(),
                dbo.getDireccion(),
                dbo.getTelefono(),
                dbo.getEmail(),
                dbo.getPaisOrigen(),
                dbo.getRegionOrigen(),
                dbo.getActivo() != null && dbo.getActivo()
        );
    }
}
