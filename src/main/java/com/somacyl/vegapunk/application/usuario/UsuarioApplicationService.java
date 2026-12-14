package com.somacyl.vegapunk.application.usuario;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.application.seguridad.AuditoriaService;
import com.somacyl.vegapunk.application.usuario.dto.FiltroUsuarios;
import com.somacyl.vegapunk.application.usuario.dto.PageResponse;
import com.somacyl.vegapunk.application.usuario.dto.SesionesResponse;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioRequest;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioResponse;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gestion de usuarios del ecosistema.
 *
 * Todas las operaciones reciben la {@link Sesion} del llamante y comprueban
 * rol <strong>y</strong> app antes de actuar: un administrador de Franky o de
 * Robin no ve ni modifica usuarios de la otra aplicacion, y solo
 * {@code EGGHEAD_ADMIN} de la app {@code EGGHEAD} alcance el ecosistema
 * completo.
 */
@Service
@Transactional
public class UsuarioApplicationService {
    private final UsuarioRepository repository;
    private final AuthTokenJpaRepository tokens;
    private final AuditoriaService auditoria;
    private final NotificacionesEventosService eventos;

    public UsuarioApplicationService(UsuarioRepository repository, AuthTokenJpaRepository tokens,
                                     AuditoriaService auditoria,
                                     NotificacionesEventosService eventos) {
        this.repository = repository;
        this.tokens = tokens;
        this.auditoria = auditoria;
        this.eventos = eventos;
    }

    public UsuarioResponse crear(Sesion sesion, UsuarioRequest request) {
        App app = parseApp(request.getApp());
        exigirQuePuedaGestionar(sesion, app);
        Rol rol = Rol.parse(request.getRol());
        validarRolApp(rol, app);
        if (repository.existePorUsernameYApp(request.getUsername(), app)) {
            throw new IllegalArgumentException("El nombre de usuario ya existe en esa aplicacion");
        }
        if (repository.existePorEmailYApp(request.getEmail(), app)) {
            throw new IllegalArgumentException("El email ya existe en esa aplicacion");
        }
        String hash = PasswordHasher.hash(request.getPassword());
        Usuario usuario = Usuario.crearNuevo(request.getUsername(), request.getEmail(), hash,
                request.getNombre(), request.getApellidos(), rol, app);
        Usuario guardado = repository.guardar(usuario);
        auditoria.registrar(sesion, "USUARIO_CREADO", "usuario", guardado.getUsername(), app,
                "Usuario " + guardado.getUsername() + " creado con rol " + rol.name());
        avisar(sesion, "USUARIOS", "USUARIO_CREADO", "INFO", app.name(),
                "Nuevo usuario creado", "Se ha creado un nuevo usuario en la aplicacion "
                        + app + ". Usuario: " + guardado.getUsername()
                        + ". Rol asignado: " + rol.name() + ".",
                guardado.getUsername(), null);
        return UsuarioResponse.desde(guardado);
    }

    /** Usuarios visibles para la sesion: todos si es plataforma, si no solo los de su app. */
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarVisibles(Sesion sesion) {
        exigirQuePuedaConsultar(sesion);
        return repository.listarTodos().stream()
                .filter(u -> sesion.puedeGestionar(u.getApp()))
                .map(UsuarioResponse::desde)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarVisible(Sesion sesion, Long id) {
        Usuario usuario = buscar(id);
        exigirQuePuedaGestionar(sesion, usuario.getApp());
        return UsuarioResponse.desde(usuario);
    }

    public UsuarioResponse actualizar(Sesion sesion, Long id, UsuarioRequest request) {
        Usuario usuario = buscar(id);
        // La app de destino sale del registro existente: el cuerpo no puede
        // mover un usuario a otra aplicacion.
        exigirQuePuedaGestionar(sesion, usuario.getApp());
        Rol rol = Rol.parse(request.getRol());
        validarRolApp(rol, usuario.getApp());
        Rol rolAnterior = usuario.getRol();
        usuario.actualizarDatos(request.getNombre(), request.getApellidos(), request.getEmail(), rol);
        Usuario guardado = repository.guardar(usuario);
        auditoria.registrar(sesion, "USUARIO_ACTUALIZADO", "usuario", guardado.getUsername(),
                guardado.getApp(), "Datos de " + guardado.getUsername() + " actualizados"
                        + (rolAnterior != rol ? " (rol: " + rolAnterior + " -> " + rol + ")" : ""));
        if (rolAnterior != rol) {
            avisar(sesion, "USUARIOS", "USUARIO_ROL_CAMBIADO", "WARNING", guardado.getApp().name(),
                    "Rol de usuario cambiado", "El usuario " + guardado.getUsername() + " en "
                            + guardado.getApp() + " ha pasado de " + rolAnterior + " a " + rol + ".",
                    guardado.getUsername(), null);
        }
        return UsuarioResponse.desde(guardado);
    }

    public void eliminar(Sesion sesion, Long id) {
        Usuario usuario = buscar(id);
        exigirQuePuedaGestionar(sesion, usuario.getApp());
        if (usuario.getId().equals(sesion.usuarioId())) {
            throw new IllegalArgumentException("No puedes eliminar tu propia cuenta");
        }
        String username = usuario.getUsername();
        App app = usuario.getApp();
        repository.eliminar(id);
        auditoria.registrar(sesion, "USUARIO_ELIMINADO", "usuario", username, app,
                "Usuario " + username + " eliminado");
        avisar(sesion, "USUARIOS", "USUARIO_ELIMINADO", "WARNING", app.name(),
                "Usuario eliminado", "Se ha eliminado el usuario " + username
                        + " de la aplicacion " + app + ".",
                username, null);
    }

    public void cambiarEstado(Sesion sesion, Long id, boolean activo) {
        Usuario usuario = buscar(id);
        exigirQuePuedaGestionar(sesion, usuario.getApp());
        if (!activo && usuario.getId().equals(sesion.usuarioId())) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta");
        }
        if (activo) usuario.activar();
        else usuario.desactivar();
        repository.guardar(usuario);
        auditoria.registrar(sesion, activo ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO",
                "usuario", usuario.getUsername(), usuario.getApp(),
                "Usuario " + usuario.getUsername() + (activo ? " activado" : " desactivado"));
        avisar(sesion, "USUARIOS", activo ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO",
                activo ? "INFO" : "WARNING", usuario.getApp().name(),
                activo ? "Usuario activado" : "Usuario desactivado",
                "El usuario " + usuario.getUsername() + " de " + usuario.getApp()
                        + " ha sido " + (activo ? "activado" : "desactivado") + ".",
                usuario.getUsername(), null);
    }

    // ------------------------------------------------------------------
    // Listado paginado, contrasenas y sesiones
    // ------------------------------------------------------------------

    /**
     * Listado administrativo paginado. El alcance lo manda la sesion: la
     * plataforma puede filtrar por cualquier aplicacion, un administrador de
     * aplicacion solo obtendra usuarios de la suya aunque pida otra.
     */
    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listarPaginado(Sesion sesion, FiltroUsuarios filtro,
                                                        int pagina, int tamano) {
        exigirQuePuedaConsultar(sesion);
        App alcance = sesion.esPlataforma() ? filtro.app() : sesion.app();
        int paginaSegura = Math.max(0, pagina);
        int tamanoSeguro = Math.min(Math.max(1, tamano), FiltroUsuarios.TAMANO_MAXIMO);

        List<Usuario> todos = repository.listarFiltrados(
                alcance, filtro.rol(), filtro.activo(), filtro.busqueda());

        int total = todos.size();
        int desde = (int) Math.min((long) paginaSegura * tamanoSeguro, total);
        int hasta = Math.min(desde + tamanoSeguro, total);
        List<UsuarioResponse> items = todos.subList(desde, hasta).stream()
                .map(UsuarioResponse::desde)
                .collect(Collectors.toList());
        return PageResponse.de(items, paginaSegura, tamanoSeguro, total);
    }

    /**
     * Cambia la contrasena y revoca todas las sesiones abiertas del usuario,
     * para que nadie siga usando el token emitido con la clave anterior.
     * La contrasena nunca se devuelve ni se registra.
     */
    public void restablecerPassword(Sesion sesion, Long id, String password) {
        Usuario usuario = buscar(id);
        exigirQuePuedaGestionar(sesion, usuario.getApp());
        usuario.cambiarPassword(PasswordHasher.hash(password));
        repository.guardar(usuario);
        tokens.revocarTodasDe(id);
        auditoria.registrar(sesion, "CREDENCIAL_CAMBIADA", "usuario", usuario.getUsername(),
                usuario.getApp(), "Contrasena restablecida para " + usuario.getUsername()
                        + " (sesiones revocadas)");
        avisar(sesion, "SEGURIDAD", "CREDENCIAL_CAMBIADA", "WARNING", usuario.getApp().name(),
                "Contrasena restablecida", "Se ha restablecido la contrasena de "
                        + usuario.getUsername() + " en " + usuario.getApp()
                        + " y se han revocado sus sesiones.",
                usuario.getUsername(), null);
    }

    /** Publicar un evento nunca debe romper la operacion de negocio. */
    private void avisar(Sesion sesion, String categoria, String tipo, String severidad, String app,
                        String titulo, String descripcion, String afectado, String dedupeClave) {
        try {
            eventos.publicar(categoria, tipo, severidad, app, titulo, descripcion,
                    sesion == null ? null : sesion.username(), afectado, dedupeClave);
        } catch (RuntimeException ignorada) {
            // El evento queda como mucho sin enviar; la operacion ya termino.
        }
    }

    /** Ultimo acceso y sesiones activas, sin exponer el valor de los tokens. */
    @Transactional(readOnly = true)
    public SesionesResponse sesiones(Sesion sesion, Long id) {
        Usuario usuario = buscar(id);
        exigirQuePuedaGestionar(sesion, usuario.getApp());

        List<AuthTokenDbo> abiertas = tokens.findByUsuarioIdAndRevocadoFalse(id);
        LocalDateTime ultimoAcceso = tokens.ultimoAccesoDe(id).orElse(usuario.getFechaCreacion());
        LocalDateTime caduca = abiertas.stream()
                .map(AuthTokenDbo::getExpiraEn)
                .max(Comparator.naturalOrder())
                .orElse(null);
        return new SesionesResponse(id, ultimoAcceso, abiertas.size(), caduca);
    }

    // ------------------------------------------------------------------
    // Autorizacion
    // ------------------------------------------------------------------

    private void exigirQuePuedaConsultar(Sesion sesion) {
        if (sesion.esAdminDeAlgunaApp()) {
            return;
        }
        throw new AutorizacionDenegadaException(
                "La sesion " + sesion.descripcion() + " no tiene privilegios de administracion");
    }

    private void exigirQuePuedaGestionar(Sesion sesion, App app) {
        if (sesion.puedeGestionar(app)) {
            return;
        }
        throw new AutorizacionDenegadaException(
                "La sesion " + sesion.descripcion() + " no gestiona usuarios de " + app);
    }

    // ------------------------------------------------------------------
    // Validacion de entrada
    // ------------------------------------------------------------------

    private Usuario buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
    }

    /**
     * {@code null} o vacio conserva el comportamiento historico (FRANKY).
     * Una cadena desconocida produce 400 en lugar de silenciosamente FRANKY.
     */
    private App parseApp(String app) {
        if (app == null || app.isBlank()) return App.FRANKY;
        try {
            return App.valueOf(app.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Aplicacion desconocida: " + app);
        }
    }

    /** Cada rol solo existe en la aplicacion de la que es propio. */
    private void validarRolApp(Rol rol, App app) {
        if (rol.appPropia() != app) {
            throw new IllegalArgumentException("Rol no valido para " + app);
        }
    }
}
