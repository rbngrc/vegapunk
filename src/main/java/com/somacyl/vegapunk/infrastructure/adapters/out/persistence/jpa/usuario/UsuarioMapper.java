package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.usuario;

import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper {
    public UsuarioDbo toDbo(Usuario usuario) {
        if (usuario == null) return null;
        return UsuarioDbo.builder()
                .id(usuario.getId())
                .username(usuario.getUsername())
                .email(usuario.getEmail())
                .passwordHash(usuario.getPasswordHash())
                .nombre(usuario.getNombre())
                .apellidos(usuario.getApellidos())
                .rol(usuario.getRol())
                .app(usuario.getApp())
                .activo(usuario.isActivo())
                .alcanceJson(usuario.getAlcanceJson())
                .fechaCreacion(usuario.getFechaCreacion())
                .build();
    }

    public Usuario toDomain(UsuarioDbo dbo) {
        if (dbo == null) return null;
        return Usuario.reconstruir(
                dbo.getId(),
                dbo.getUsername(),
                dbo.getEmail(),
                dbo.getPasswordHash(),
                dbo.getNombre(),
                dbo.getApellidos(),
                dbo.getRol(),
                dbo.getApp(),
                dbo.getActivo(),
                dbo.getAlcanceJson(),
                dbo.getFechaCreacion());
    }
}
