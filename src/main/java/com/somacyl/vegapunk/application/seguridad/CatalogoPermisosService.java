package com.somacyl.vegapunk.application.seguridad;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolPermisoJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Catalogo de permisos por aplicacion. Cada aplicacion declara los suyos
 * (alta manual o sincronizacion idempotente desde su backend); el codigo es
 * estable y unico por aplicacion. Una app solo puede tocar su propio catalogo
 * (o la plataforma, cualquiera).
 */
@Service
public class CatalogoPermisosService {

    public static final Set<String> ALCANCES_VALIDOS = Set.of(
            "GLOBAL", "ORGANIZACION", "CENTRO",
            "PROYECTOS_ASIGNADOS", "RECURSOS_ASIGNADOS", "PROPIO");

    private static final Pattern CODIGO = Pattern.compile("^[a-z][a-z0-9_]*\\.[a-z][a-z0-9_]*$");

    public record PermisoDto(Long id, String app, String codigo, String recurso, String accion,
                             String nombre, String descripcion, boolean activo,
                             List<String> alcancesSoportados, long rolesAsociados) {
    }

    public record PermisoAlta(String codigo, String recurso, String accion, String nombre,
                              String descripcion, List<String> alcancesSoportados) {
    }

    public record PermisoSync(String codigo, String nombre, String descripcion,
                              List<String> alcancesSoportados) {
    }

    private final PermisoJpaRepository permisos;
    private final RolPermisoJpaRepository rolPermisos;
    private final AuditoriaService auditoria;
    private final NotificacionesEventosService eventos;

    public CatalogoPermisosService(PermisoJpaRepository permisos, RolPermisoJpaRepository rolPermisos,
                                   AuditoriaService auditoria, NotificacionesEventosService eventos) {
        this.permisos = permisos;
        this.rolPermisos = rolPermisos;
        this.auditoria = auditoria;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<PermisoDto> listar(Sesion sesion, App app) {
        if (!sesion.esAdminDeAlgunaApp()) {
            throw new AutorizacionDenegadaException(
                    "La sesion " + sesion.descripcion() + " no puede consultar el catalogo de permisos");
        }
        App alcance = sesion.esPlataforma() ? app : sesion.app();
        List<PermisoDbo> lista = alcance == null
                ? Arrays.stream(App.values())
                        .flatMap(a -> permisos.findByAppOrderByCodigoAsc(a).stream()).toList()
                : permisos.findByAppOrderByCodigoAsc(alcance);
        return lista.stream().map(this::aDto).toList();
    }

    @Transactional
    public PermisoDto crear(Sesion sesion, App app, PermisoAlta alta) {
        exigirGestion(sesion, app);
        validarCodigo(alta.codigo(), alta.recurso(), alta.accion());
        if (permisos.existsByAppAndCodigo(app, alta.codigo())) {
            throw new IllegalArgumentException("Ya existe el permiso " + alta.codigo() + " en " + app);
        }
        PermisoDbo dbo = nuevo(app, alta.codigo(), alta.recurso(), alta.accion(),
                alta.nombre(), alta.descripcion(), alta.alcancesSoportados());
        PermisoDbo guardado = permisos.save(dbo);
        auditoria.registrar(sesion, "PERMISO_CREADO", "permiso", guardado.getCodigo(), app,
                "Permiso " + guardado.getCodigo() + " creado en el catalogo");
        eventos.publicar("ROLES_PERMISOS", "PERMISO_CREADO", "INFO", app.name(),
                "Nuevo permiso en el catalogo", "Se ha registrado " + guardado.getCodigo()
                        + " en " + app + ".", sesion.username(), guardado.getCodigo(), null);
        return aDto(guardado);
    }

    @Transactional
    public PermisoDto actualizar(Sesion sesion, Long id, String nombre, String descripcion,
                                 Boolean activo, List<String> alcancesSoportados) {
        PermisoDbo dbo = buscar(id);
        exigirGestion(sesion, dbo.getApp());
        if (nombre != null && !nombre.isBlank()) dbo.setNombre(nombre.trim());
        if (descripcion != null) dbo.setDescripcion(descripcion);
        if (activo != null) dbo.setActivo(activo);
        if (alcancesSoportados != null && !alcancesSoportados.isEmpty()) {
            dbo.setAlcancesSoportados(validarAlcances(alcancesSoportados));
        }
        dbo.setActualizadoEn(LocalDateTime.now());
        PermisoDbo guardado = permisos.save(dbo);
        auditoria.registrar(sesion, "PERMISO_ACTUALIZADO", "permiso", guardado.getCodigo(),
                guardado.getApp(), "Permiso " + guardado.getCodigo() + " actualizado");
        return aDto(guardado);
    }

    /**
     * Sincronizacion idempotente desde el backend de una aplicacion: crea los
     * permisos que falten y actualiza nombre/descripcion de los existentes.
     * Nunca borra ni desactiva los que no vengan en la lista.
     */
    @Transactional
    public int sincronizar(Sesion sesion, App app, List<PermisoSync> items) {
        exigirGestion(sesion, app);
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("La sincronizacion no trae ningun permiso");
        }
        int guardados = 0;
        for (PermisoSync item : items) {
            int punto = item.codigo() == null ? -1 : item.codigo().indexOf('.');
            if (punto <= 0) {
                throw new IllegalArgumentException("Codigo de permiso no valido: " + item.codigo());
            }
            String recurso = item.codigo().substring(0, punto);
            String accion = item.codigo().substring(punto + 1);
            validarCodigo(item.codigo(), recurso, accion);

            PermisoDbo dbo = permisos.findByAppAndCodigo(app, item.codigo()).orElseGet(() -> {
                PermisoDbo nuevo = nuevo(app, item.codigo(), recurso, accion,
                        item.nombre(), item.descripcion(), item.alcancesSoportados());
                return nuevo;
            });
            if (dbo.getId() != null) {
                dbo.setNombre(item.nombre() != null && !item.nombre().isBlank()
                        ? item.nombre() : dbo.getNombre());
                if (item.descripcion() != null) dbo.setDescripcion(item.descripcion());
                if (item.alcancesSoportados() != null && !item.alcancesSoportados().isEmpty()) {
                    dbo.setAlcancesSoportados(validarAlcances(item.alcancesSoportados()));
                }
                dbo.setActualizadoEn(LocalDateTime.now());
            }
            permisos.save(dbo);
            guardados++;
        }
        auditoria.registrar(sesion, "CATALOGO_SINCRONIZADO", "aplicacion", app.name(), app,
                "Catalogo de " + app + " sincronizado (" + guardados + " permisos)");
        eventos.publicar("ROLES_PERMISOS", "CATALOGO_SINCRONIZADO", "INFO", app.name(),
                "Catalogo de permisos sincronizado",
                "La aplicacion " + app + " ha sincronizado su catalogo (" + guardados + " permisos).",
                sesion.username(), app.name(), null);
        return guardados;
    }

    // ------------------------------------------------------------------

    static void exigirGestion(Sesion sesion, App app) {
        if (!sesion.puedeGestionar(app)) {
            throw new AutorizacionDenegadaException("La sesion " + sesion.descripcion()
                    + " no gestiona el catalogo de " + app);
        }
    }

    static String validarAlcances(List<String> alcances) {
        List<String> limpios = alcances.stream()
                .map(a -> a == null ? "" : a.trim().toUpperCase())
                .filter(a -> !a.isBlank())
                .distinct()
                .toList();
        for (String alcance : limpios) {
            if (!ALCANCES_VALIDOS.contains(alcance)) {
                throw new IllegalArgumentException("Alcance no valido: " + alcance);
            }
        }
        return limpios.isEmpty() ? "GLOBAL" : String.join(",", limpios);
    }

    static List<String> parsearAlcances(String almacenado) {
        if (almacenado == null || almacenado.isBlank()) return List.of("GLOBAL");
        return Arrays.stream(almacenado.split(","))
                .map(String::trim).filter(s -> !s.isBlank()).toList();
    }

    private PermisoDbo nuevo(App app, String codigo, String recurso, String accion,
                             String nombre, String descripcion, List<String> alcances) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del permiso es obligatorio");
        }
        PermisoDbo dbo = new PermisoDbo();
        dbo.setApp(app);
        dbo.setCodigo(codigo.trim().toLowerCase());
        dbo.setRecurso(recurso.trim().toLowerCase());
        dbo.setAccion(accion.trim().toLowerCase());
        dbo.setNombre(nombre.trim());
        dbo.setDescripcion(descripcion);
        dbo.setActivo(true);
        dbo.setAlcancesSoportados(alcances == null || alcances.isEmpty()
                ? "GLOBAL" : validarAlcances(alcances));
        LocalDateTime ahora = LocalDateTime.now();
        dbo.setCreadoEn(ahora);
        dbo.setActualizadoEn(ahora);
        return dbo;
    }

    private void validarCodigo(String codigo, String recurso, String accion) {
        if (codigo == null || !CODIGO.matcher(codigo.trim()).matches()
                || recurso == null || accion == null
                || !codigo.trim().equalsIgnoreCase(recurso.trim() + "." + accion.trim())) {
            throw new IllegalArgumentException(
                    "El codigo debe ser recurso.accion en minusculas, p. ej. parcelas.crear");
        }
    }

    private PermisoDbo buscar(Long id) {
        return permisos.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Permiso no encontrado"));
    }

    private PermisoDto aDto(PermisoDbo dbo) {
        return new PermisoDto(dbo.getId(), dbo.getApp().name(), dbo.getCodigo(), dbo.getRecurso(),
                dbo.getAccion(), dbo.getNombre(), dbo.getDescripcion(), dbo.isActivo(),
                parsearAlcances(dbo.getAlcancesSoportados()),
                dbo.getId() == null ? 0 : rolPermisos.countByPermisoId(dbo.getId()));
    }
}
