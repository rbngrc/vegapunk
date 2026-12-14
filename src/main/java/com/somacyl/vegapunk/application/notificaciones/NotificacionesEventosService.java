package com.somacyl.vegapunk.application.notificaciones;

import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.DestinatarioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.DestinatarioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.PreferenciaJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

/**
 * Publicacion de eventos y generacion de envios (outbox) segun las
 * preferencias de cada destinatario. Nunca envia correo en el hilo de la
 * peticion: solo inserta filas PENDIENTE (o NO_CONFIGURADO si no hay SMTP).
 *
 * <p>Deduplicacion: si llega un evento con la misma clave en los ultimos
 * 10 minutos se descarta, para que una caida no genere cientos de correos.</p>
 */
@Service
public class NotificacionesEventosService {

    public static final Set<String> CATEGORIAS = Set.of(
            "USUARIOS", "ROLES_PERMISOS", "SEGURIDAD", "PLATAFORMA", "ADMINISTRACION");

    public static final Map<String, Integer> SEVERIDADES = Map.of(
            "INFO", 0, "WARNING", 1, "ERROR", 2, "CRITICAL", 3);

    private static final int VENTANA_DEDUPE_MINUTOS = 10;

    private final EventoJpaRepository eventos;
    private final EnvioJpaRepository envios;
    private final DestinatarioJpaRepository destinatarios;
    private final PreferenciaJpaRepository preferencias;
    private final CorreoSender correo;

    public NotificacionesEventosService(EventoJpaRepository eventos, EnvioJpaRepository envios,
                                        DestinatarioJpaRepository destinatarios,
                                        PreferenciaJpaRepository preferencias, CorreoSender correo) {
        this.eventos = eventos;
        this.envios = envios;
        this.destinatarios = destinatarios;
        this.preferencias = preferencias;
        this.correo = correo;
    }

    /**
     * @return id del evento creado, o {@code null} si se deduplico.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long publicar(String categoria, String tipo, String severidad, String app,
                         String titulo, String descripcion, String actor, String afectado,
                         String dedupeClave) {
        String categoriaOk = categoria == null ? "PLATAFORMA" : categoria.trim().toUpperCase();
        String severidadOk = severidad == null ? "INFO" : severidad.trim().toUpperCase();
        if (!CATEGORIAS.contains(categoriaOk)) {
            throw new IllegalArgumentException("Categoria de evento no valida: " + categoria);
        }
        if (!SEVERIDADES.containsKey(severidadOk)) {
            throw new IllegalArgumentException("Severidad no valida: " + severidad);
        }

        if (dedupeClave != null && !dedupeClave.isBlank()) {
            var recientes = eventos.findByDedupeClaveAndMomentoAfter(dedupeClave,
                    LocalDateTime.now().minusMinutes(VENTANA_DEDUPE_MINUTOS));
            if (!recientes.isEmpty()) {
                return null;
            }
        }

        EventoDbo evento = new EventoDbo();
        evento.setMomento(LocalDateTime.now());
        evento.setCategoria(categoriaOk);
        evento.setTipo(tipo);
        evento.setSeveridad(severidadOk);
        evento.setApp(app);
        evento.setTitulo(titulo);
        evento.setDescripcion(descripcion);
        evento.setActor(actor);
        evento.setAfectado(afectado);
        evento.setDedupeClave(dedupeClave);
        EventoDbo guardado = eventos.save(evento);

        for (DestinatarioDbo destinatario : destinatarios.findByActivoTrue()) {
            if (!esElegible(destinatario, categoriaOk, severidadOk)) {
                continue;
            }
            EnvioDbo envio = new EnvioDbo();
            envio.setEventoId(guardado.getId());
            envio.setDestinatarioId(destinatario.getId());
            envio.setEstado(correo.configurado() ? "PENDIENTE" : "NO_CONFIGURADO");
            envio.setCreadoEn(LocalDateTime.now());
            envios.save(envio);
        }
        return guardado.getId();
    }

    /**
     * Envio forzado (verificacion de destinatario, correo de prueba): ignora preferencias.
     * Debe participar en la transaccion del llamante (REQUIRED): si abriera una
     * nueva, la fila del destinatario aun sin confirmar de la externa no seria
     * visible y la FK de notif_envios fallaria en PostgreSQL.
     */
    @Transactional
    public EnvioDbo crearEnvioForzado(Long eventoId, Long destinatarioId) {
        EnvioDbo envio = new EnvioDbo();
        envio.setEventoId(eventoId);
        envio.setDestinatarioId(destinatarioId);
        envio.setEstado(correo.configurado() ? "PENDIENTE" : "NO_CONFIGURADO");
        envio.setCreadoEn(LocalDateTime.now());
        return envios.save(envio);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public EventoDbo crearEvento(String categoria, String tipo, String severidad, String app,
                                 String titulo, String descripcion, String actor, String afectado) {
        EventoDbo evento = new EventoDbo();
        evento.setMomento(LocalDateTime.now());
        evento.setCategoria(categoria);
        evento.setTipo(tipo);
        evento.setSeveridad(severidad);
        evento.setApp(app);
        evento.setTitulo(titulo);
        evento.setDescripcion(descripcion);
        evento.setActor(actor);
        evento.setAfectado(afectado);
        return eventos.save(evento);
    }

    private boolean esElegible(DestinatarioDbo destinatario, String categoria, String severidad) {
        if (destinatario.isEsPrincipal()) {
            return true;
        }
        if (destinatario.getVerificadoEn() == null) {
            return false;
        }
        var preferencia = preferencias.findByDestinatarioIdAndCategoria(destinatario.getId(), categoria);
        if (preferencia.isPresent()) {
            var pref = preferencia.get();
            int minima = SEVERIDADES.getOrDefault(pref.getSeveridadMinima(), 0);
            return pref.isActivo() && SEVERIDADES.getOrDefault(severidad, 0) >= minima;
        }
        // Sin preferencia configurada: solo avisos relevantes (anti-spam).
        return SEVERIDADES.getOrDefault(severidad, 0) >= SEVERIDADES.get("WARNING");
    }
}
