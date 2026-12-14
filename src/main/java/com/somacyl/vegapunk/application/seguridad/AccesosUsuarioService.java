package com.somacyl.vegapunk.application.seguridad;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDenegadoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDenegadoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolDefinicionDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolDefinicionJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.UsuarioRolDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.UsuarioRolJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Ficha de accesos de un usuario: roles personalizados asignados (siempre de
 * su aplicacion), denegaciones explicitas y permisos efectivos con origen.
 * El rol heredado (usuarios.rol) no se modifica desde aqui.
 */
@Service
public class AccesosUsuarioService {

    public record AccesosDto(Long usuarioId, String username, String appPrincipal,
                             String rolPrincipal, boolean activo,
                             List<RolesDefinicionService.RolDto> rolesAsignados,
                             List<String> permisosDenegados,
                             List<PermisosEfectivosService.PermisoEfectivoDto> permisosEfectivos) {
    }

    private final UsuarioRepository usuarios;
    private final RolDefinicionJpaRepository roles;
    private final PermisoJpaRepository permisos;
    private final UsuarioRolJpaRepository usuarioRoles;
    private final PermisoDenegadoJpaRepository denegados;
    private final PermisosEfectivosService efectivos;
    private final AuditoriaService auditoria;
    private final NotificacionesEventosService eventos;

    public AccesosUsuarioService(UsuarioRepository usuarios, RolDefinicionJpaRepository roles,
                                 PermisoJpaRepository permisos,
                                 UsuarioRolJpaRepository usuarioRoles,
                                 PermisoDenegadoJpaRepository denegados,
                                 PermisosEfectivosService efectivos,
                                 AuditoriaService auditoria,
                                 NotificacionesEventosService eventos) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.permisos = permisos;
        this.usuarioRoles = usuarioRoles;
        this.denegados = denegados;
        this.efectivos = efectivos;
        this.auditoria = auditoria;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public AccesosDto ficha(Sesion sesion, Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        exigirGestion(sesion, usuario);
        var rolesAsignados = usuarioRoles.findByUsuarioId(usuarioId).stream()
                .map(UsuarioRolDbo::getRol)
                .map(this::aRolDto)
                .toList();
        var denegadosCodigos = denegados.findByUsuarioId(usuarioId).stream()
                .map(d -> permisos.findById(d.getPermisoId()).map(PermisoDbo::getCodigo).orElse("?"))
                .toList();
        return new AccesosDto(usuario.getId(), usuario.getUsername(), usuario.getApp().name(),
                usuario.getRol().name(), usuario.isActivo(), rolesAsignados, denegadosCodigos,
                efectivos.efectivosDe(usuario, usuario.getApp()));
    }

    @Transactional
    public void asignarRol(Sesion sesion, Long usuarioId, Long rolId) {
        Usuario usuario = buscarUsuario(usuarioId);
        exigirGestion(sesion, usuario);
        RolDefinicionDbo rol = roles.findById(rolId)
                .orElseThrow(() -> new IllegalArgumentException("Rol no encontrado"));
        if (rol.getApp() != usuario.getApp()) {
            throw new IllegalArgumentException("El rol " + rol.getCodigo() + " es de "
                    + rol.getApp() + " y el usuario pertenece a " + usuario.getApp());
        }
        if (!rol.isActivo()) {
            throw new IllegalArgumentException("El rol " + rol.getCodigo() + " esta desactivado");
        }
        if (!usuarioRoles.existsByUsuarioIdAndRolId(usuarioId, rolId)) {
            UsuarioRolDbo asignacion = new UsuarioRolDbo();
            asignacion.setUsuarioId(usuarioId);
            asignacion.setRol(rol);
            usuarioRoles.save(asignacion);
        }
        String detalle = "Rol " + rol.getCodigo() + " asignado a " + usuario.getUsername();
        auditoria.registrar(sesion, "ROL_ASIGNADO", "usuario", usuario.getUsername(),
                usuario.getApp(), detalle);
        eventos.publicar("USUARIOS", "ROL_ASIGNADO", "INFO", usuario.getApp().name(),
                "Rol asignado a un usuario", detalle + " en " + usuario.getApp() + ".",
                sesion.username(), usuario.getUsername(), null);
    }

    @Transactional
    public void retirarRol(Sesion sesion, Long usuarioId, Long rolId) {
        Usuario usuario = buscarUsuario(usuarioId);
        exigirGestion(sesion, usuario);
        usuarioRoles.findByUsuarioIdAndRolId(usuarioId, rolId).ifPresent(asignacion -> {
            usuarioRoles.delete(asignacion);
            String detalle = "Rol " + asignacion.getRol().getCodigo()
                    + " retirado a " + usuario.getUsername();
            auditoria.registrar(sesion, "ROL_RETIRADO", "usuario", usuario.getUsername(),
                    usuario.getApp(), detalle);
            eventos.publicar("USUARIOS", "ROL_RETIRADO", "WARNING", usuario.getApp().name(),
                    "Rol retirado a un usuario", detalle + " en " + usuario.getApp() + ".",
                    sesion.username(), usuario.getUsername(), null);
        });
    }

    @Transactional
    public void denegarPermiso(Sesion sesion, Long usuarioId, Long permisoId) {
        Usuario usuario = buscarUsuario(usuarioId);
        exigirGestion(sesion, usuario);
        PermisoDbo permiso = permisos.findById(permisoId)
                .orElseThrow(() -> new IllegalArgumentException("Permiso no encontrado"));
        if (permiso.getApp() != usuario.getApp()) {
            throw new IllegalArgumentException("El permiso " + permiso.getCodigo()
                    + " es de otra aplicacion");
        }
        if (denegados.findByUsuarioIdAndPermisoId(usuarioId, permisoId).isEmpty()) {
            PermisoDenegadoDbo dbo = new PermisoDenegadoDbo();
            dbo.setUsuarioId(usuarioId);
            dbo.setPermisoId(permisoId);
            denegados.save(dbo);
        }
        auditoria.registrar(sesion, "PERMISO_DENEGADO", "usuario", usuario.getUsername(),
                usuario.getApp(), "Permiso " + permiso.getCodigo() + " denegado a "
                        + usuario.getUsername());
        eventos.publicar("SEGURIDAD", "PERMISO_DENEGADO", "WARNING", usuario.getApp().name(),
                "Permiso denegado a un usuario",
                "Se ha denegado explicitamente " + permiso.getCodigo() + " a "
                        + usuario.getUsername() + " en " + usuario.getApp() + ".",
                sesion.username(), usuario.getUsername(), null);
    }

    @Transactional
    public void quitarDenegacion(Sesion sesion, Long usuarioId, Long permisoId) {
        Usuario usuario = buscarUsuario(usuarioId);
        exigirGestion(sesion, usuario);
        denegados.findByUsuarioIdAndPermisoId(usuarioId, permisoId).ifPresent(dbo -> {
            denegados.delete(dbo);
            auditoria.registrar(sesion, "PERMISO_DENEGACION_RETIRADA", "usuario",
                    usuario.getUsername(), usuario.getApp(),
                    "Denegacion del permiso " + permisoId + " retirada a " + usuario.getUsername());
        });
    }

    // ------------------------------------------------------------------

    private void exigirGestion(Sesion sesion, Usuario usuario) {
        if (!sesion.puedeGestionar(usuario.getApp())) {
            throw new AutorizacionDenegadaException("La sesion " + sesion.descripcion()
                    + " no gestiona accesos de " + usuario.getApp());
        }
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarios.buscarPorId(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
    }

    private RolesDefinicionService.RolDto aRolDto(RolDefinicionDbo rol) {
        return new RolesDefinicionService.RolDto(rol.getId(), rol.getApp().name(), rol.getCodigo(),
                rol.getNombre(), rol.getDescripcion(), rol.isActivo(), rol.isSistema(), 0,
                0, 0);
    }
}
