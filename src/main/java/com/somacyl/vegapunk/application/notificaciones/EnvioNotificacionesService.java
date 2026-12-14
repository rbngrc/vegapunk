package com.somacyl.vegapunk.application.notificaciones;

import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.DestinatarioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Despachador asincrono de la bandeja de salida: procesa los envios
 * PENDIENTE/FALLIDO vencidos, reintenta con espera creciente (maximo 5
 * intentos) y nunca se ejecuta en el hilo de una peticion HTTP.
 */
@Service
public class EnvioNotificacionesService {

    private static final Logger log = LoggerFactory.getLogger(EnvioNotificacionesService.class);
    private static final int MAX_INTENTOS = 5;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final EnvioJpaRepository envios;
    private final EventoJpaRepository eventos;
    private final DestinatarioJpaRepository destinatarios;
    private final CorreoSender correo;
    private final String urlPublica;

    public EnvioNotificacionesService(EnvioJpaRepository envios, EventoJpaRepository eventos,
                                      DestinatarioJpaRepository destinatarios, CorreoSender correo,
                                      @Value("${egghead.public-url:http://localhost:5174}") String urlPublica) {
        this.envios = envios;
        this.eventos = eventos;
        this.destinatarios = destinatarios;
        this.correo = correo;
        this.urlPublica = urlPublica;
    }

    @Scheduled(initialDelay = 15000, fixedDelay = 30000)
    @Transactional
    public void procesarPendientes() {
        if (!correo.configurado()) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now();
        List<EnvioDbo> candidatos = envios.findByEstadoInOrderByCreadoEnAsc(List.of("PENDIENTE", "FALLIDO"));
        int procesados = 0;
        for (EnvioDbo envio : candidatos) {
            if (procesados >= 20) break;
            boolean vencido = envio.getProximoIntentoEn() == null
                    || !envio.getProximoIntentoEn().isAfter(ahora);
            if (!vencido) continue;
            intentar(envio);
            procesados++;
        }
    }

    /** Intenta un envio concreto (lo usa el programador y el correo de prueba). */
    @Transactional
    public EnvioDbo intentar(EnvioDbo envio) {
        if (!correo.configurado()) {
            envio.setEstado("NO_CONFIGURADO");
            return envios.save(envio);
        }
        var evento = eventos.findById(envio.getEventoId()).orElse(null);
        var destinatario = envio.getDestinatarioEmail() == null || envio.getDestinatarioEmail().isBlank()
                ? destinatarios.findById(envio.getDestinatarioId()).orElse(null) : null;
        String emailDestino = envio.getDestinatarioEmail() != null && !envio.getDestinatarioEmail().isBlank()
                ? envio.getDestinatarioEmail()
                : (destinatario == null ? null : destinatario.getEmail());
        if (evento == null || emailDestino == null) {
            envio.setEstado("FALLIDO");
            envio.setUltimoError("Evento o destinatario no encontrado");
            return envios.save(envio);
        }
        try {
            correo.enviar(emailDestino, asuntoDe(evento), cuerpoDe(evento));
            envio.setEstado("ENVIADO");
            envio.setIntentos(envio.getIntentos() + 1);
            envio.setEnviadoEn(LocalDateTime.now());
            envio.setUltimoError(null);
            envio.setProximoIntentoEn(null);
        } catch (RuntimeException e) {
            int intentos = envio.getIntentos() + 1;
            envio.setIntentos(intentos);
            envio.setEstado("FALLIDO");
            envio.setUltimoError(truncar(e.getMessage(), 500));
            if (intentos >= MAX_INTENTOS) {
                envio.setProximoIntentoEn(null);
            } else {
                long esperaMinutos = Math.min(30L, 1L << Math.min(intentos, 5));
                envio.setProximoIntentoEn(LocalDateTime.now().plusMinutes(esperaMinutos));
            }
            log.warn("Fallo de envio de notificacion {} a {} (intento {}): {}",
                    envio.getId(), emailDestino, intentos, e.getMessage());
        }
        return envios.save(envio);
    }

    String asuntoDe(EventoDbo evento) {
        return "[EGGHEAD] " + evento.getTitulo();
    }

    String cuerpoDe(EventoDbo evento) {
        StringBuilder cuerpo = new StringBuilder();
        cuerpo.append("Egghead - Consola de administracion del ecosistema\n")
                .append("--------------------------------------------------\n");
        if (evento.getApp() != null) {
            cuerpo.append("Aplicacion: ").append(evento.getApp()).append('\n');
        }
        cuerpo.append("Tipo de evento: ").append(evento.getTipo())
                .append(" (").append(evento.getCategoria()).append(")\n");
        cuerpo.append("Severidad: ").append(evento.getSeveridad()).append('\n');
        cuerpo.append("Fecha: ").append(FORMATO.format(evento.getMomento())).append('\n');
        if (evento.getDescripcion() != null && !evento.getDescripcion().isBlank()) {
            cuerpo.append("\n").append(evento.getDescripcion()).append('\n');
        }
        if (evento.getActor() != null && !evento.getActor().isBlank()) {
            cuerpo.append("\nActor: ").append(evento.getActor()).append('\n');
        }
        if (evento.getAfectado() != null && !evento.getAfectado().isBlank()) {
            cuerpo.append("Afectado: ").append(evento.getAfectado()).append('\n');
        }
        cuerpo.append("\nConsulta el detalle en Egghead: ").append(urlPublica).append('\n');
        return cuerpo.toString();
    }

    private static String truncar(String texto, int max) {
        if (texto == null) return null;
        return texto.substring(0, Math.min(texto.length(), max));
    }
}
