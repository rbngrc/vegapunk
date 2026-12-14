package com.somacyl.vegapunk.application.seguridad;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolDefinicionDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolDefinicionJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolPermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolPermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.UsuarioRolJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Roles definidos en base de datos (personalizados + los de sistema del enum).
 * Un rol pertenece a una sola aplicacion y solo puede llevar permisos de esa
 * misma aplicacion. Los de sistema estan protegidos: no se editan, no se
 * desactivan y no se eliminan; si se pueden duplicar como base de uno nuevo.
 */
@Service
public class RolesDefinicionService {

    private static final Pattern CODIGO = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    public record RolPermisoDto(Long permisoId, String codigo, String alcance) {
    }

    public record RolDto(Long id, String app, String codigo, String nombre, String descripcion,
                         boolean activo, boolean sistema, int permisos,
                         long usuariosAsignados, long usuariosLegado) {
    }

    public record UsuarioRolDto(Long usuarioId, String username, String email, boolean activo,
                                String origen) {
    }

    private final RolDefinicionJpaRepository roles;
    private final PermisoJpaRepository permisos;
    private final RolPermisoJpaRepository rolPermisos;
    private final UsuarioRolJpaRepository usuarioRoles;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;
    private final NotificacionesEventosService eventos;

    public RolesDefinicionService(RolDefinicionJpaRepository roles, PermisoJpaRepository permisos,
                                  RolPermisoJpaRepository rolPermisos,
                                  UsuarioRolJpaRepository usuarioRoles,
                                  UsuarioRepository usuarios,
                                  AuditoriaService auditoria,
                                  NotificacionesEventosService eventos) {
        this.roles = roles;
        this.permisos = permisos;
        this.rolPermisos = rolPermisos;
        this.usuarioRoles = usuarioRoles;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<RolDto> listar(Sesion sesion, App app) {
        if (!sesion.esAdminDeAlgunaApp()) {
            throw new AutorizacionDenegadaException(
                    "La sesion " + sesion.descripcion() + " no puede consultar los roles");
        }
        App alcance = sesion.esPlataforma() ? app : sesion.app();
        List<RolDefinicionDbo> lista = alcance == null
                ? java.util.Arrays.stream(App.values())
                        .flatMap(a -> roles.findByAppOrderByCodigoAsc(a).stream()).toList()
                : roles.findByAppOrderByCodigoAsc(alcance);
        return lista.stream().map(this::aDto).toList();
    }

    @Transactional
    public RolDto crear(Sesion sesion, App app, String codigo, String nombre, String descripcion) {
        CatalogoPermisosService.exigirGestion(sesion, app);
        String codigoOk = validarCodigo(codigo);
        if (roles.existsByAppAndCodigo(app, codigoOk)) {
            throw new IllegalArgumentException("Ya existe el rol " + codigoOk + " en " + app);
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del rol es obligatorio");
        }
        RolDefinicionDbo dbo = new RolDefinicionDbo();
        dbo.setApp(app);
        dbo.setCodigo(codigoOk);
        dbo.setNombre(nombre.trim());
        dbo.setDescripcion(descripcion);
        dbo.setActivo(true);
        dbo.setSistema(false);
        LocalDateTime ahora = LocalDateTime.now();
        dbo.setCreadoEn(ahora);
        dbo.setActualizadoEn(ahora);
        RolDefinicionDbo guardado = roles.save(dbo);
        auditoria.registrar(sesion, "ROL_CREADO", "rol", guardado.getCodigo(), app,
                "Rol " + guardado.getCodigo() + " creado en " + app);
        eventos.publicar("ROLES_PERMISOS", "ROL_CREADO", "INFO", app.name(),
                "Nuevo rol creado", "Se ha creado el rol " + guardado.getCodigo()
                        + " en la aplicacion " + app + ".",
                sesion.username(), guardado.getCodigo(), null);
        return aDto(guardado);
    }

    @Transactional
    public RolDto actualizar(Sesion sesion, Long id, String nombre, String descripcion) {
        RolDefinicionDbo dbo = buscar(id);
        exigirNoSistema(dbo, "editar");
        CatalogoPermisosService.exigirGestion(sesion, dbo.getApp());
        if (nombre != null && !nombre.isBlank()) dbo.setNombre(nombre.trim());
        if (descripcion != null) dbo.setDescripcion(descripcion);
        dbo.setActualizadoEn(LocalDateTime.now());
        RolDefinicionDbo guardado = roles.save(dbo);
        auditoria.registrar(sesion, "ROL_ACTUALIZADO", "rol", guardado.getCodigo(),
                guardado.getApp(), "Rol " + guardado.getCodigo() + " actualizado");
        eventos.publicar("ROLES_PERMISOS", "ROL_ACTUALIZADO", "INFO", guardado.getApp().name(),
                "Rol actualizado", "Se ha actualizado el rol " + guardado.getCodigo()
                        + " en " + guardado.getApp() + ".",
                sesion.username(), guardado.getCodigo(), null);
        return aDto(guardado);
    }

    @Transactional
    public RolDto cambiarActivo(Sesion sesion, Long id, boolean activo) {
        RolDefinicionDbo dbo = buscar(id);
        exigirNoSistema(dbo, "activar/desactivar");
        CatalogoPermisosService.exigirGestion(sesion, dbo.getApp());
        dbo.setActivo(activo);
        dbo.setActualizadoEn(LocalDateTime.now());
        RolDefinicionDbo guardado = roles.save(dbo);
        auditoria.registrar(sesion, activo ? "ROL_ACTIVADO" : "ROL_DESACTIVADO", "rol",
                guardado.getCodigo(), guardado.getApp(),
                "Rol " + guardado.getCodigo() + (activo ? " activado" : " desactivado"));
        eventos.publicar("ROLES_PERMISOS", activo ? "ROL_ACTIVADO" : "ROL_DESACTIVADO",
                activo ? "INFO" : "WARNING", guardado.getApp().name(),
                "Rol " + (activo ? "activado" : "desactivado"),
                "El rol " + guardado.getCodigo() + " de " + guardado.getApp()
                        + " ha sido " + (activo ? "activado" : "desactivado") + ".",
                sesion.username(), guardado.getCodigo(), null);
        return aDto(guardado);
    }

    @Transactional
    public void eliminar(Sesion sesion, Long id) {
        RolDefinicionDbo dbo = buscar(id);
        exigirNoSistema(dbo, "eliminar");
        CatalogoPermisosService.exigirGestion(sesion, dbo.getApp());
        if (!usuarioRoles.findByRolId(id).isEmpty()) {
            throw new IllegalArgumentException(
                    "El rol tiene usuarios asignados; retireselos antes de eliminarlo");
        }
        rolPermisos.deleteByRolId(id);
        roles.delete(dbo);
        auditoria.registrar(sesion, "ROL_ELIMINADO", "rol", dbo.getCodigo(), dbo.getApp(),
                "Rol " + dbo.getCodigo() + " eliminado");
        eventos.publicar("ROLES_PERMISOS", "ROL_ELIMINADO", "WARNING", dbo.getApp().name(),
                "Rol eliminado", "Se ha eliminado el rol " + dbo.getCodigo()
                        + " de " + dbo.getApp() + ".",
                sesion.username(), dbo.getCodigo(), null);
    }

    @Transactional
    public RolDto duplicar(Sesion sesion, Long id, String nuevoCodigo, String nuevoNombre) {
        RolDefinicionDbo origen = buscar(id);
        CatalogoPermisosService.exigirGestion(sesion, origen.getApp());
        String codigoOk = nuevoCodigo == null || nuevoCodigo.isBlank()
                ? codigoLibre(origen.getApp(), origen.getCodigo() + "_COPIA")
                : validarCodigo(nuevoCodigo);
        if (roles.existsByAppAndCodigo(origen.getApp(), codigoOk)) {
            throw new IllegalArgumentException("Ya existe el rol " + codigoOk + " en " + origen.getApp());
        }
        RolDefinicionDbo copia = new RolDefinicionDbo();
        copia.setApp(origen.getApp());
        copia.setCodigo(codigoOk);
        copia.setNombre(nuevoNombre == null || nuevoNombre.isBlank()
                ? origen.getNombre() + " (copia)" : nuevoNombre.trim());
        copia.setDescripcion(origen.getDescripcion());
        copia.setActivo(true);
        copia.setSistema(false);
        LocalDateTime ahora = LocalDateTime.now();
        copia.setCreadoEn(ahora);
        copia.setActualizadoEn(ahora);
        RolDefinicionDbo guardado = roles.save(copia);
        for (RolPermisoDbo rp : rolPermisos.findByRolId(origen.getId())) {
            RolPermisoDbo nuevo = new RolPermisoDbo();
            nuevo.setRol(guardado);
            nuevo.setPermiso(rp.getPermiso());
            nuevo.setAlcance(rp.getAlcance());
            rolPermisos.save(nuevo);
        }
        auditoria.registrar(sesion, "ROL_DUPLICADO", "rol", guardado.getCodigo(),
                guardado.getApp(), "Rol " + origen.getCodigo() + " duplicado como " + codigoOk);
        return aDto(guardado);
    }

    @Transactional(readOnly = true)
    public List<RolPermisoDto> permisosDe(Sesion sesion, Long id) {
        RolDefinicionDbo dbo = buscar(id);
        CatalogoPermisosService.exigirGestion(sesion, dbo.getApp());
        return rolPermisos.findByRolId(id).stream()
                .map(rp -> new RolPermisoDto(rp.getPermiso().getId(), rp.getPermiso().getCodigo(), rp.getAlcance()))
                .toList();
    }

    /** Reemplaza el conjunto completo de permisos del rol (solo personalizados). */
    @Transactional
    public List<RolPermisoDto> fijarPermisos(Sesion sesion, Long id, List<RolPermisoDto> deseados) {
        RolDefinicionDbo dbo = buscar(id);
        exigirNoSistema(dbo, "modificar los permisos de");
        CatalogoPermisosService.exigirGestion(sesion, dbo.getApp());

        // Validar todo antes de tocar nada.
        record Validado(PermisoDbo permiso, String alcance) {
        }
        java.util.List<Validado> validados = new java.util.ArrayList<>();
        if (deseados != null) {
            for (RolPermisoDto deseado : deseados) {
                PermisoDbo permiso = permisos.findById(deseado.permisoId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Permiso no encontrado: " + deseado.permisoId()));
                if (permiso.getApp() != dbo.getApp()) {
                    throw new IllegalArgumentException("El permiso " + permiso.getCodigo()
                            + " es de " + permiso.getApp() + " y el rol es de " + dbo.getApp());
                }
                String alcance = deseado.alcance() == null ? "GLOBAL" : deseado.alcance().trim().toUpperCase();
                if (!CatalogoPermisosService.parsearAlcances(permiso.getAlcancesSoportados())
                        .contains(alcance)) {
                    throw new IllegalArgumentException("Alcance " + alcance + " no soportado por "
                            + permiso.getCodigo() + " (soporta: " + permiso.getAlcancesSoportados() + ")");
                }
                validados.add(new Validado(permiso, alcance));
            }
        }

        rolPermisos.deleteByRolId(id);
        rolPermisos.flush();
        for (Validado v : validados) {
            RolPermisoDbo nuevo = new RolPermisoDbo();
            nuevo.setRol(dbo);
            nuevo.setPermiso(v.permiso());
            nuevo.setAlcance(v.alcance());
            rolPermisos.save(nuevo);
        }
        auditoria.registrar(sesion, "ROL_PERMISOS_MODIFICADOS", "rol", dbo.getCodigo(),
                dbo.getApp(), "Permisos del rol " + dbo.getCodigo() + " actualizados ("
                        + validados.size() + " permisos)");
        eventos.publicar("ROLES_PERMISOS", "ROL_PERMISOS_MODIFICADOS", "WARNING",
                dbo.getApp().name(), "Permisos de un rol modificados",
                "Se han actualizado los permisos del rol " + dbo.getCodigo() + " en "
                        + dbo.getApp() + " (" + validados.size() + " permisos).",
                sesion.username(), dbo.getCodigo(), null);
        return permisosDe(sesion, id);
    }

    @Transactional(readOnly = true)
    public List<UsuarioRolDto> usuariosDe(Sesion sesion, Long id) {
        RolDefinicionDbo dbo = buscar(id);
        CatalogoPermisosService.exigirGestion(sesion, dbo.getApp());
        java.util.List<UsuarioRolDto> resultado = new java.util.ArrayList<>();
        for (var asignacion : usuarioRoles.findByRolId(id)) {
            usuarios.buscarPorId(asignacion.getUsuarioId()).ifPresent(u ->
                    resultado.add(new UsuarioRolDto(u.getId(), u.getUsername(), u.getEmail(),
                            u.isActivo(), "ASIGNADO")));
        }
        // Rol heredado (columna usuarios.rol): solo para roles de sistema.
        if (dbo.isSistema()) {
            try {
                var rolEnum = com.somacyl.vegapunk.domain.model.usuario.Rol.valueOf(dbo.getCodigo());
                for (Usuario u : usuarios.listarTodos()) {
                    if (u.getRol() == rolEnum && u.getApp() == dbo.getApp()) {
                        resultado.add(new UsuarioRolDto(u.getId(), u.getUsername(), u.getEmail(),
                                u.isActivo(), "LEGADO"));
                    }
                }
            } catch (IllegalArgumentException ignorada) {
                // Codigo sin enum: no hay usuarios legados.
            }
        }
        return resultado;
    }

    // ------------------------------------------------------------------

    private String codigoLibre(App app, String base) {
        String candidato = base;
        int sufijo = 2;
        while (roles.existsByAppAndCodigo(app, candidato)) {
            candidato = base + "_" + sufijo++;
        }
        return candidato;
    }

    private String validarCodigo(String codigo) {
        if (codigo == null || !CODIGO.matcher(codigo.trim().toUpperCase()).matches()) {
            throw new IllegalArgumentException(
                    "El codigo del rol debe ser MAYUSCULAS, numeros y guiones bajos, p. ej. OPERARIO_ZONA");
        }
        return codigo.trim().toUpperCase();
    }

    private void exigirNoSistema(RolDefinicionDbo dbo, String operacion) {
        if (dbo.isSistema()) {
            throw new IllegalArgumentException("El rol de sistema " + dbo.getCodigo()
                    + " esta protegido: no se puede " + operacion);
        }
    }

    private RolDefinicionDbo buscar(Long id) {
        return roles.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rol no encontrado"));
    }

    private RolDto aDto(RolDefinicionDbo dbo) {
        long asignados = usuarioRoles.findByRolId(dbo.getId()).size();
        long legado = 0;
        if (dbo.isSistema()) {
            try {
                var rolEnum = com.somacyl.vegapunk.domain.model.usuario.Rol.valueOf(dbo.getCodigo());
                legado = usuarios.listarTodos().stream()
                        .filter(u -> u.getRol() == rolEnum && u.getApp() == dbo.getApp())
                        .count();
            } catch (IllegalArgumentException ignorada) {
                legado = 0;
            }
        }
        return new RolDto(dbo.getId(), dbo.getApp().name(), dbo.getCodigo(), dbo.getNombre(),
                dbo.getDescripcion(), dbo.isActivo(), dbo.isSistema(),
                rolPermisos.findByRolId(dbo.getId()).size(), asignados, legado);
    }
}
