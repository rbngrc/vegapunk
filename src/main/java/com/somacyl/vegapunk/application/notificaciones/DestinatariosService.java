package com.somacyl.vegapunk.application.notificaciones;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.seguridad.AuditoriaService;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.DestinatarioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.DestinatarioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.PreferenciaDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.PreferenciaJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Destinatarios de notificaciones, preferencias por categoria, verificacion
 * por correo e historial de envios. Solo la plataforma administra esta
 * pantalla; el correo administrativo principal no esta codificado en el
 * codigo: se crea (y se puede cambiar) desde Egghead.
 */
@Service
@Transactional
public class DestinatariosService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public record PreferenciaDto(String categoria, String severidadMinima, boolean activo) {
    }

    public record DestinatarioDto(Long id, String email, String nombre, boolean activo,
                                  boolean esPrincipal, boolean verificado,
                                  List<PreferenciaDto> preferencias) {
    }

    public record ConfigDto(boolean configurado, String host, Integer puerto, String desde,
                            boolean tls, boolean ssl) {
    }

    public record HistorialDto(Long envioId, String estado, int intentos, String ultimoError,
                               LocalDateTime creadoEn, LocalDateTime enviadoEn,
                               String destinatarioEmail, String categoria, String tipo,
                               String severidad, String app, String titulo) {
    }

    public record PruebaResultado(boolean enviado, String estado, String mensaje) {
    }

    private final DestinatarioJpaRepository destinatarios;
    private final PreferenciaJpaRepository preferencias;
    private final EventoJpaRepository eventos;
    private final EnvioJpaRepository envios;
    private final CorreoSender correo;
    private final NotificacionesEventosService eventosService;
    private final EnvioNotificacionesService envioService;
    private final AuditoriaService auditoria;

    public DestinatariosService(DestinatarioJpaRepository destinatarios,
                                PreferenciaJpaRepository preferencias,
                                EventoJpaRepository eventos,
                                EnvioJpaRepository envios,
                                CorreoSender correo,
                                NotificacionesEventosService eventosService,
                                EnvioNotificacionesService envioService,
                                AuditoriaService auditoria) {
        this.destinatarios = destinatarios;
        this.preferencias = preferencias;
        this.eventos = eventos;
        this.envios = envios;
        this.correo = correo;
        this.eventosService = eventosService;
        this.envioService = envioService;
        this.auditoria = auditoria;
    }

    // ---------------- Destinatarios ----------------

    @Transactional(readOnly = true)
    public List<DestinatarioDto> listar(Sesion sesion) {
        exigirPlataforma(sesion);
        return destinatarios.findAll().stream()
                .sorted((a, b) -> Boolean.compare(b.isEsPrincipal(), a.isEsPrincipal()))
                .map(this::aDto).toList();
    }

    public DestinatarioDto crear(Sesion sesion, String email, String nombre, Boolean esPrincipal) {
        exigirPlataforma(sesion);
        String emailOk = validarEmail(email);
        if (destinatarios.existsByEmailIgnoreCase(emailOk)) {
            throw new IllegalArgumentException("Ya existe un destinatario con ese correo");
        }
        DestinatarioDbo dbo = new DestinatarioDbo();
        dbo.setEmail(emailOk);
        dbo.setNombre(nombre);
        dbo.setActivo(true);
        dbo.setEsPrincipal(Boolean.TRUE.equals(esPrincipal));
        dbo.setCreadoEn(LocalDateTime.now());
        if (dbo.isEsPrincipal()) {
            desmarcarPrincipal();
        }
        String tokenVerificacion = emitirTokenVerificacion(dbo);
        // Flush antes del envio de verificacion: la FK de notif_envios apunta
        // a esta fila y debe insertarse antes dentro de la misma transaccion.
        DestinatarioDbo guardado = destinatarios.saveAndFlush(dbo);
        enviarCorreoVerificacion(sesion, guardado, tokenVerificacion);
        auditoria.registrar(sesion, "DESTINATARIO_CREADO", "destinatario", guardado.getEmail(),
                null, "Destinatario de notificaciones creado");
        eventoSeguro(sesion, "DESTINATARIO_CREADO",
                "Nuevo destinatario de notificaciones: " + guardado.getEmail());
        return aDto(guardado);
    }

    public DestinatarioDto actualizar(Sesion sesion, Long id, String email, String nombre,
                                      Boolean activo, Boolean esPrincipal) {
        exigirPlataforma(sesion);
        DestinatarioDbo dbo = buscar(id);
        String emailNuevo = email == null ? dbo.getEmail() : validarEmail(email);
        boolean cambiaEmail = !emailNuevo.equalsIgnoreCase(dbo.getEmail());
        if (cambiaEmail && destinatarios.existsByEmailIgnoreCase(emailNuevo)) {
            throw new IllegalArgumentException("Ya existe un destinatario con ese correo");
        }
        dbo.setEmail(emailNuevo);
        if (nombre != null) dbo.setNombre(nombre);
        if (activo != null) dbo.setActivo(activo);
        if (Boolean.TRUE.equals(esPrincipal)) {
            desmarcarPrincipal();
            dbo.setEsPrincipal(true);
        } else if (esPrincipal != null) {
            dbo.setEsPrincipal(false);
        }
        String tokenVerificacion = null;
        if (cambiaEmail) {
            dbo.setVerificadoEn(null);
            tokenVerificacion = emitirTokenVerificacion(dbo);
        }
        DestinatarioDbo guardado = destinatarios.saveAndFlush(dbo);
        if (cambiaEmail) {
            enviarCorreoVerificacion(sesion, guardado, tokenVerificacion);
        }
        auditoria.registrar(sesion, "DESTINATARIO_ACTUALIZADO", "destinatario", guardado.getEmail(),
                null, "Destinatario de notificaciones actualizado");
        return aDto(guardado);
    }

    public void eliminar(Sesion sesion, Long id) {
        exigirPlataforma(sesion);
        DestinatarioDbo dbo = buscar(id);
        if (envios.countByDestinatarioId(id) > 0) {
            throw new IllegalArgumentException(
                    "Este destinatario tiene envios registrados; desactivelo en lugar de borrarlo");
        }
        destinatarios.delete(dbo);
        auditoria.registrar(sesion, "DESTINATARIO_ELIMINADO", "destinatario", dbo.getEmail(),
                null, "Destinatario de notificaciones eliminado");
    }

    public DestinatarioDto fijarPreferencias(Sesion sesion, Long destinatarioId,
                                             List<PreferenciaDto> preferencias) {
        exigirPlataforma(sesion);
        DestinatarioDbo dbo = buscar(destinatarioId);
        if (preferencias != null) {
            for (PreferenciaDto pref : preferencias) {
                String categoria = pref.categoria() == null ? "" : pref.categoria().trim().toUpperCase();
                String severidad = pref.severidadMinima() == null ? "WARNING"
                        : pref.severidadMinima().trim().toUpperCase();
                if (!NotificacionesEventosService.CATEGORIAS.contains(categoria)) {
                    throw new IllegalArgumentException("Categoria no valida: " + pref.categoria());
                }
                if (!NotificacionesEventosService.SEVERIDADES.containsKey(severidad)) {
                    throw new IllegalArgumentException("Severidad no valida: " + pref.severidadMinima());
                }
                PreferenciaDboJpa(destinatarioId, categoria, severidad, pref.activo());
            }
        }
        auditoria.registrar(sesion, "PREFERENCIAS_NOTIFICACION", "destinatario", dbo.getEmail(),
                null, "Preferencias de notificaciones actualizadas");
        return aDto(dbo);
    }

    private void PreferenciaDboJpa(Long destinatarioId, String categoria, String severidad, boolean activo) {
        PreferenciaDbo dbo = this.preferencias
                .findByDestinatarioIdAndCategoria(destinatarioId, categoria)
                .orElseGet(PreferenciaDbo::new);
        dbo.setDestinatarioId(destinatarioId);
        dbo.setCategoria(categoria);
        dbo.setSeveridadMinima(severidad);
        dbo.setActivo(activo);
        this.preferencias.save(dbo);
    }

    // ---------------- Verificacion ----------------

    /** Confirmacion publica con el token recibido por correo (hash comparado). */
    public void verificarPorToken(String email, String token) {
        String emailOk = email == null ? "" : email.trim().toLowerCase();
        DestinatarioDbo dbo = destinatarios.findByEmailIgnoreCase(emailOk)
                .orElseThrow(() -> new IllegalArgumentException("Destinatario no encontrado"));
        if (dbo.getVerificadoEn() != null) {
            return;
        }
        if (dbo.getVerificacionTokenHash() == null || dbo.getVerificacionExpiraEn() == null
                || dbo.getVerificacionExpiraEn().isBefore(LocalDateTime.now())
                || token == null || !PasswordHasher.coincide(token, dbo.getVerificacionTokenHash())) {
            throw new IllegalArgumentException("Token de verificacion no valido o caducado");
        }
        dbo.setVerificadoEn(LocalDateTime.now());
        dbo.setVerificacionTokenHash(null);
        dbo.setVerificacionExpiraEn(null);
        destinatarios.save(dbo);
    }

    /** Verificacion manual por un administrador de plataforma (sin correo). */
    public DestinatarioDto marcarVerificado(Sesion sesion, Long id) {
        exigirPlataforma(sesion);
        DestinatarioDbo dbo = buscar(id);
        dbo.setVerificadoEn(LocalDateTime.now());
        dbo.setVerificacionTokenHash(null);
        dbo.setVerificacionExpiraEn(null);
        DestinatarioDbo guardado = destinatarios.save(dbo);
        auditoria.registrar(sesion, "DESTINATARIO_VERIFICADO", "destinatario", guardado.getEmail(),
                null, "Destinatario verificado manualmente");
        return aDto(guardado);
    }

    // ---------------- Configuracion, prueba e historial ----------------

    @Transactional(readOnly = true)
    public ConfigDto configuracion(Sesion sesion) {
        exigirPlataforma(sesion);
        CorreoSender.Info info = correo.info();
        return new ConfigDto(info.configurado(), info.host(), info.puerto(), info.desde(),
                info.tls(), info.ssl());
    }

    public PruebaResultado enviarPrueba(Sesion sesion, Long destinatarioId) {
        exigirPlataforma(sesion);
        DestinatarioDbo dbo = buscar(destinatarioId);
        EventoDbo evento = eventosService.crearEvento("ADMINISTRACION", "PRUEBA_CORREO", "INFO",
                null, "Correo de prueba de Egghead",
                "Este es un correo de prueba del sistema de notificaciones de Egghead. "
                        + "Si lo has recibido, el SMTP esta correctamente configurado.",
                sesion.username(), dbo.getEmail());
        EnvioDbo envio = eventosService.crearEnvioForzado(evento.getId(), dbo.getId());
        if (!correo.configurado()) {
            auditoria.registrar(sesion, "CORREO_PRUEBA_NO_CONFIGURADO", "destinatario",
                    dbo.getEmail(), null, "SMTP no configurado; no se ha enviado el correo de prueba");
            return new PruebaResultado(false, "NO_CONFIGURADO",
                    "El correo no se ha enviado: SMTP no configurado (EGGHEAD_MAIL_HOST). "
                            + "El evento queda registrado en el historial.");
        }
        EnvioDbo resultado = envioService.intentar(envio);
        auditoria.registrar(sesion, "CORREO_PRUEBA", "destinatario", dbo.getEmail(), null,
                "Correo de prueba: " + resultado.getEstado());
        boolean ok = "ENVIADO".equals(resultado.getEstado());
        return new PruebaResultado(ok, resultado.getEstado(),
                ok ? "Correo de prueba enviado a " + dbo.getEmail()
                        : "Fallo el envio (" + resultado.getEstado() + "): "
                        + resultado.getUltimoError());
    }

    @Transactional(readOnly = true)
    public Page<HistorialDto> historial(Sesion sesion, String estado, String app, String categoria,
                                        String severidad, int pagina, int tamano) {
        exigirPlataforma(sesion);
        List<EnvioDbo> todos = envios.findAllByOrderByCreadoEnDesc(PageRequest.of(0, 500)).getContent();
        List<HistorialDto> filtrados = todos.stream()
                .map(envio -> {
                    EventoDbo evento = eventos.findById(envio.getEventoId()).orElse(null);
                    String destEmail = envio.getDestinatarioEmail() != null && !envio.getDestinatarioEmail().isBlank()
                            ? envio.getDestinatarioEmail()
                            : envio.getDestinatarioId() == null ? "?"
                            : destinatarios.findById(envio.getDestinatarioId())
                                    .map(DestinatarioDbo::getEmail).orElse("?");
                    return new HistorialDto(envio.getId(), envio.getEstado(), envio.getIntentos(),
                            envio.getUltimoError(), envio.getCreadoEn(), envio.getEnviadoEn(),
                            destEmail,
                            evento == null ? null : evento.getCategoria(),
                            evento == null ? null : evento.getTipo(),
                            evento == null ? null : evento.getSeveridad(),
                            evento == null ? null : evento.getApp(),
                            evento == null ? null : evento.getTitulo());
                })
                .filter(h -> estado == null || estado.isBlank()
                        || estado.equalsIgnoreCase(h.estado()))
                .filter(h -> app == null || app.isBlank()
                        || app.equalsIgnoreCase(h.app() == null ? "" : h.app()))
                .filter(h -> categoria == null || categoria.isBlank()
                        || categoria.equalsIgnoreCase(h.categoria() == null ? "" : h.categoria()))
                .filter(h -> severidad == null || severidad.isBlank()
                        || severidad.equalsIgnoreCase(h.severidad() == null ? "" : h.severidad()))
                .toList();
        int tamanoSeguro = Math.min(Math.max(1, tamano), 100);
        int desde = Math.min(Math.max(0, pagina) * tamanoSeguro, filtrados.size());
        int hasta = Math.min(desde + tamanoSeguro, filtrados.size());
        return new PageImpl<>(filtrados.subList(desde, hasta),
                PageRequest.of(Math.max(0, pagina), tamanoSeguro), filtrados.size());
    }

    // ---------------- Utilidades ----------------

    private void exigirPlataforma(Sesion sesion) {
        if (!sesion.esPlataforma()) {
            throw new AutorizacionDenegadaException("La sesion " + sesion.descripcion()
                    + " no es de plataforma; las notificaciones las administra Egghead");
        }
    }

    private String validarEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Direccion de correo no valida");
        }
        return email.trim().toLowerCase();
    }

    private void desmarcarPrincipal() {
        destinatarios.findByActivoTrue().stream()
                .filter(DestinatarioDbo::isEsPrincipal)
                .forEach(d -> {
                    d.setEsPrincipal(false);
                    destinatarios.save(d);
                });
        destinatarios.findAll().stream()
                .filter(DestinatarioDbo::isEsPrincipal)
                .forEach(d -> {
                    d.setEsPrincipal(false);
                    destinatarios.save(d);
                });
    }

    private String emitirTokenVerificacion(DestinatarioDbo dbo) {
        String token = UUID.randomUUID().toString() + UUID.randomUUID().toString().replace("-", "");
        dbo.setVerificacionTokenHash(PasswordHasher.hash(token));
        dbo.setVerificacionExpiraEn(LocalDateTime.now().plusDays(7));
        dbo.setVerificadoEn(null);
        // El token en claro solo viaja en el correo de verificacion; no se
        // guarda en BD ni se devuelve por API.
        return token;
    }

    private void enviarCorreoVerificacion(Sesion sesion, DestinatarioDbo dbo, String token) {
        EventoDbo evento = eventosService.crearEvento("ADMINISTRACION",
                "VERIFICACION_DESTINATARIO", "INFO", null,
                "Confirma tu direccion de correo para las notificaciones de Egghead",
                "Se ha solicitado recibir notificaciones de Egghead en esta direccion. "
                        + "Confirma con este token (valido 7 dias): " + token
                        + "\n\nO marca la verificacion desde Egghead si eres administrador.",
                sesion == null ? null : sesion.username(), dbo.getEmail());
        eventosService.crearEnvioForzado(evento.getId(), dbo.getId());
    }

    private void eventoSeguro(Sesion sesion, String tipo, String descripcion) {
        try {
            eventosService.publicar("ADMINISTRACION", tipo, "INFO", null, descripcion,
                    descripcion, sesion == null ? null : sesion.username(), null, null);
        } catch (RuntimeException ignorada) {
            // Notificar nunca debe romper la operacion administrativa.
        }
    }

    private DestinatarioDbo buscar(Long id) {
        return destinatarios.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Destinatario no encontrado"));
    }

    private DestinatarioDto aDto(DestinatarioDbo dbo) {
        List<PreferenciaDto> prefs = preferencias.findByDestinatarioId(dbo.getId()).stream()
                .map(p -> new PreferenciaDto(p.getCategoria(), p.getSeveridadMinima(), p.isActivo()))
                .toList();
        return new DestinatarioDto(dbo.getId(), dbo.getEmail(), dbo.getNombre(), dbo.isActivo(),
                dbo.isEsPrincipal(), dbo.getVerificadoEn() != null, prefs);
    }
}
