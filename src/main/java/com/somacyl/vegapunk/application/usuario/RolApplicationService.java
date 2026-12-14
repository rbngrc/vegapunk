package com.somacyl.vegapunk.application.usuario;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.usuario.dto.RolResponse;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioResponse;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Catalogo de roles y sus usuarios.
 *
 * No se han anadido roles: se expone el enum existente distinguiendo los
 * roles de plataforma ({@code EGGHEAD_ADMIN}) de los especificos de cada
 * aplicacion, y filtrando por el alcance de la sesion.
 */
@Service
@Transactional(readOnly = true)
public class RolApplicationService {

    private final UsuarioRepository repository;

    public RolApplicationService(UsuarioRepository repository) {
        this.repository = repository;
    }

    public List<RolResponse> listarRoles(Sesion sesion) {
        exigirQuePuedaConsultar(sesion);

        Map<Rol, Long> conteos = repository.listarTodos().stream()
                .filter(u -> sesion.puedeGestionar(u.getApp()))
                .collect(Collectors.groupingBy(Usuario::getRol, Collectors.counting()));

        return Arrays.stream(Rol.values())
                .filter(rol -> sesion.puedeGestionar(rol.appPropia()))
                .map(rol -> new RolResponse(
                        rol.name(),
                        rol.appPropia().name(),
                        RolResponse.etiquetaDe(rol.name()),
                        rol.esPlataforma(),
                        rol.esAdminDe(rol.appPropia()),
                        conteos.getOrDefault(rol, 0L).intValue()))
                .collect(Collectors.toList());
    }

    public List<UsuarioResponse> usuariosPorRol(Sesion sesion, String nombreRol) {
        exigirQuePuedaConsultar(sesion);
        Rol rol = Rol.parse(nombreRol);

        return repository.listarTodos().stream()
                .filter(u -> u.getRol() == rol)
                .filter(u -> sesion.puedeGestionar(u.getApp()))
                .map(UsuarioResponse::desde)
                .collect(Collectors.toList());
    }

    private void exigirQuePuedaConsultar(Sesion sesion) {
        if (sesion.esAdminDeAlgunaApp()) {
            return;
        }
        throw new AutorizacionDenegadaException(
                "La sesion " + sesion.descripcion() + " no tiene privilegios de administracion");
    }
}
