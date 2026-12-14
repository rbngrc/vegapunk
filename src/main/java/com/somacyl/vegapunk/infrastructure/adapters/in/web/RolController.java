package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.usuario.RolApplicationService;
import com.somacyl.vegapunk.application.usuario.dto.RolResponse;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioResponse;
import com.somacyl.vegapunk.infrastructure.security.RequiereSesion;
import com.somacyl.vegapunk.infrastructure.security.SesionContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catalogo de roles y sus usuarios.
 *
 * <p>No se han anadido roles: se expone el enum existente distinguiendo los de
 * plataforma de los especificos de cada aplicacion, filtrados por el alcance de
 * la sesion.</p>
 */
@RestController
@RequestMapping("/api/v1/roles")
@RequiereSesion
public class RolController {

    private final RolApplicationService service;

    public RolController(RolApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<RolResponse>> listar() {
        return ResponseEntity.ok(service.listarRoles(SesionContext.obligatoria()));
    }

    @GetMapping("/{rol}/usuarios")
    public ResponseEntity<List<UsuarioResponse>> usuariosPorRol(@PathVariable String rol) {
        return ResponseEntity.ok(service.usuariosPorRol(SesionContext.obligatoria(), rol));
    }
}
