package com.somacyl.vegapunk.application.seguridad;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDenegadoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolPermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolPermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.UsuarioRolDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.UsuarioRolJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Permisos efectivos de un usuario en una aplicacion.
 *
 * <p>Reglas: nada se concede por omision. Un permiso solo existe si lo otorga
 * el rol de sistema heredado (administrador de la app) o un rol personalizado
 * asignado y activo, el permiso esta activo, y ninguna denegacion explicita
 * del usuario lo retira. Los roles de otras aplicaciones nunca aportan
 * permisos aqui: la app pedida debe ser la del usuario.</p>
 */
@Service
@Transactional(readOnly = true)
public class PermisosEfectivosService {

    public record PermisoEfectivoDto(String codigo, String app, String alcance, String origen) {
    }

    private final UsuarioRepository usuarios;
    private final PermisoJpaRepository permisos;
    private final RolPermisoJpaRepository rolPermisos;
    private final UsuarioRolJpaRepository usuarioRoles;
    private final PermisoDenegadoJpaRepository denegados;

    public PermisosEfectivosService(UsuarioRepository usuarios, PermisoJpaRepository permisos,
                                    RolPermisoJpaRepository rolPermisos,
                                    UsuarioRolJpaRepository usuarioRoles,
                                    PermisoDenegadoJpaRepository denegados) {
        this.usuarios = usuarios;
        this.permisos = permisos;
        this.rolPermisos = rolPermisos;
        this.usuarioRoles = usuarioRoles;
        this.denegados = denegados;
    }

    /** Permisos efectivos de un usuario dentro de su propia aplicacion. */
    public List<PermisoEfectivoDto> efectivosDe(Usuario usuario, App app) {
        if (!usuario.isActivo() || usuario.getApp() != app) {
            return List.of();
        }

        Set<Long> denegadosIds = denegados.findByUsuarioId(usuario.getId()).stream()
                .map(d -> d.getPermisoId())
                .collect(Collectors.toSet());

        Map<String, PermisoEfectivoDto> resultado = new LinkedHashMap<>();

        // Rol de sistema heredado: el administrador de la app conserva su
        // capacidad actual completa sobre el catalogo de su aplicacion.
        if (usuario.getRol().esAdminDe(app)) {
            String origen = "ROL_SISTEMA:" + usuario.getRol().name();
            for (PermisoDbo permiso : permisos.findByAppAndActivoTrueOrderByCodigoAsc(app)) {
                if (!denegadosIds.contains(permiso.getId())) {
                    resultado.put(permiso.getCodigo(), new PermisoEfectivoDto(
                            permiso.getCodigo(), app.name(), "GLOBAL", origen));
                }
            }
        }

        // Roles personalizados asignados (activos) de la misma aplicacion.
        for (UsuarioRolDbo asignacion : usuarioRoles.findByUsuarioId(usuario.getId())) {
            var rol = asignacion.getRol();
            if (!rol.isActivo() || rol.getApp() != app) {
                continue;
            }
            for (RolPermisoDbo rp : rolPermisos.findByRolId(rol.getId())) {
                PermisoDbo permiso = rp.getPermiso();
                if (!permiso.isActivo() || denegadosIds.contains(permiso.getId())) {
                    continue;
                }
                // Si ya lo aporto el rol de sistema, se conserva ese origen.
                resultado.putIfAbsent(permiso.getCodigo(), new PermisoEfectivoDto(
                        permiso.getCodigo(), app.name(), rp.getAlcance(), "ROL:" + rol.getCodigo()));
            }
        }

        return List.copyOf(resultado.values());
    }

    public List<PermisoEfectivoDto> efectivosDe(Long usuarioId, App app) {
        return usuarios.buscarPorId(usuarioId)
                .map(u -> efectivosDe(u, app))
                .orElse(List.of());
    }

    /** ¿Tiene el usuario el permiso concreto en la app? (mismo calculo, sin atajos). */
    public boolean tienePermiso(Usuario usuario, App app, String codigo) {
        return efectivosDe(usuario, app).stream()
                .anyMatch(p -> p.codigo().equals(codigo));
    }
}
