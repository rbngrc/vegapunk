package com.somacyl.vegapunk.application.notificaciones;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.seguridad.AuditoriaService;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService.CredencialValidada;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.CorreoSolicitudDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.CorreoSolicitudJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoDbo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Solicitudes de correo de las aplicaciones al servicio central (Fase 2).
 *
 * <p>La identidad de origen es la credencial tecnica validada; el body no
 * puede declarar app ni remitente. En esta primera version solo existe la
 * plantilla controlada {@code sistema.prueba}: la aplicacion no envia HTML,
 * asunto ni cuerpo libres. La solicitud reutiliza el outbox existente
 * ({@code notif_eventos}/{@code notif_envios}) sin duplicar el motor.</p>
 */
@Service
public class CorreoSolicitudesService {

    public static final String AMBITO_ENVIAR = "CORREO_ENVIAR";
    public static final String AMBITO_CONSULTAR = "CORREO_CONSULTAR";
    public static final String PLANTILLA_PRUEBA = "sistema.prueba";

    private static final int MAX_LONGITUD_VARIABLE = 1000;
    private static final int MAX_TOTAL_VARIABLES = 4000;
    private static final int MAX_CLAVE_IDEMPOTENCIA = 120;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final TypeReference<List<String>> TIPO_LISTA = new TypeReference<>() {
    };
    private static final TypeReference<Map<String, String>> TIPO_MAPA = new TypeReference<>() {
    };

    public record ResumenEnvios(int total, int pendientes, int enviados, int fallidos,
                                int noConfigurados) {
    }

    public record SolicitudDto(Long id, String origenApp, String plantillaCodigo, String estado,
                               LocalDateTime creadoEn, LocalDateTime actualizadoEn,
                               int totalDestinatarios, ResumenEnvios envios, String ultimoError) {
    }

    public record ResultadoCreacion(SolicitudDto solicitud, boolean creada) {
    }

    private record Plantilla(String asunto, java.util.function.Function<Map<String, String>, String> cuerpo,
                             Set<String> variablesAdmitidas) {
    }

    private static final Map<String, Plantilla> PLANTILLAS = Map.of(
            PLANTILLA_PRUEBA, new Plantilla(
                    "[Egghead] Correo de prueba",
                    variables -> "Esto es un correo de prueba del servicio central de comunicaciones de Vegapunk.\n\n"
                            + variables.getOrDefault("mensaje", "Si recibes este correo, la configuracion de envio funciona."),
                    Set.of("mensaje")));

    private final CorreoSolicitudJpaRepository solicitudes;
    private final EnvioJpaRepository envios;
    private final NotificacionesEventosService eventos;
    private final AuditoriaService auditoria;
    private final CorreoSender correo;
    private final ObjectMapper objectMapper;
    private final int maxDestinatarios;
    private final int limitePorMinuto;

    public CorreoSolicitudesService(CorreoSolicitudJpaRepository solicitudes, EnvioJpaRepository envios,
                                    NotificacionesEventosService eventos, AuditoriaService auditoria,
                                    CorreoSender correo, ObjectMapper objectMapper,
                                    @Value("${egghead.mail.max-destinatarios-por-solicitud:5}") int maxDestinatarios,
                                    @Value("${egghead.mail.limite-solicitudes-por-minuto:60}") int limitePorMinuto) {
        this.solicitudes = solicitudes;
        this.envios = envios;
        this.eventos = eventos;
        this.auditoria = auditoria;
        this.correo = correo;
        this.objectMapper = objectMapper;
        this.maxDestinatarios = Math.max(1, maxDestinatarios);
        this.limitePorMinuto = Math.max(1, limitePorMinuto);
    }

    @Transactional
    public ResultadoCreacion crear(CredencialValidada credencial, String claveIdempotencia,
                                   String plantillaCodigo, List<String> destinatarios,
                                   Map<String, String> variables) {
        CredencialesTecnicasService.exigirAmbito(credencial, AMBITO_ENVIAR);
        App origen = credencial.app();

        String clave = validarClave(claveIdempotencia);
        Plantilla plantilla = PLANTILLAS.get(plantillaCodigo == null ? "" : plantillaCodigo.trim().toLowerCase());
        if (plantilla == null) {
            throw new IllegalArgumentException("Plantilla no disponible: " + plantillaCodigo);
        }
        List<String> destinos = validarDestinatarios(destinatarios);
        Map<String, String> variablesOk = validarVariables(variables, plantilla);
        String hashContenido = contenidoHash(origen, plantillaCodigo, destinos, variablesOk);

        var existente = solicitudes.findByOrigenAppAndClaveIdempotencia(origen.name(), clave);
        if (existente.isPresent()) {
            return resolverExistente(existente.get(), hashContenido, clave);
        }

        long recientes = solicitudes.countByOrigenAppAndCreadoEnAfter(
                origen.name(), LocalDateTime.now().minusMinutes(1));
        if (recientes >= limitePorMinuto) {
            throw new LimiteExcedidoException("Limite de solicitudes por minuto alcanzado para " + origen);
        }

        String cuerpo = plantilla.cuerpo().apply(variablesOk);
        EventoDbo evento = eventos.crearEvento("CORREO", "SOLICITUD_CORREO", "INFO",
                origen.name(), plantilla.asunto(), cuerpo, credencial.identificador(), null);

        CorreoSolicitudDbo solicitud = new CorreoSolicitudDbo();
        solicitud.setOrigenApp(origen.name());
        solicitud.setPlantillaCodigo(plantillaCodigo.trim().toLowerCase());
        solicitud.setDestinatariosJson(aJson(destinos));
        solicitud.setVariablesJson(aJson(variablesOk));
        solicitud.setClaveIdempotencia(clave);
        solicitud.setContenidoHash(hashContenido);
        solicitud.setEventoId(evento.getId());
        LocalDateTime ahora = LocalDateTime.now();
        solicitud.setCreadoEn(ahora);
        solicitud.setActualizadoEn(ahora);

        CorreoSolicitudDbo guardada;
        try {
            guardada = solicitudes.saveAndFlush(solicitud);
        } catch (DataIntegrityViolationException e) {
            // Carrera: otra peticion con la misma clave gano el unique.
            var ganadora = solicitudes.findByOrigenAppAndClaveIdempotencia(origen.name(), clave);
            if (ganadora.isPresent()) {
                return resolverExistente(ganadora.get(), hashContenido, clave);
            }
            throw e;
        }

        for (String destino : destinos) {
            EnvioDbo envio = new EnvioDbo();
            envio.setEventoId(evento.getId());
            envio.setDestinatarioId(null);
            envio.setDestinatarioEmail(destino);
            envio.setEstado(correo.configurado() ? "PENDIENTE" : "NO_CONFIGURADO");
            envio.setCreadoEn(LocalDateTime.now());
            envios.save(envio);
        }

        auditoria.registrarTecnica(credencial.identificador(), "CORREO_SOLICITADO",
                "correo_solicitud", String.valueOf(guardada.getId()), origen,
                "Solicitud de correo " + plantillaCodigo + " para " + destinos.size() + " destinatario(s)");
        return new ResultadoCreacion(aDto(guardada), true);
    }

    @Transactional(readOnly = true)
    public SolicitudDto consultar(CredencialValidada credencial, Long id) {
        CredencialesTecnicasService.exigirAmbito(credencial, AMBITO_CONSULTAR);
        // Si es de otra app, 404: no se confirma ni se niega su existencia.
        CorreoSolicitudDbo solicitud = solicitudes.findByIdAndOrigenApp(id, credencial.app().name())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Solicitud no encontrada"));
        return aDto(solicitud);
    }

    // ------------------------------------------------------------------

    private ResultadoCreacion resolverExistente(CorreoSolicitudDbo existente, String hashContenido,
                                                String clave) {
        if (!hashContenido.equals(existente.getContenidoHash())) {
            throw new ConflictoIdempotenciaException(clave);
        }
        return new ResultadoCreacion(aDto(existente), false);
    }

    private SolicitudDto aDto(CorreoSolicitudDbo solicitud) {
        List<EnvioDbo> listaEnvios = solicitud.getEventoId() == null
                ? List.of() : envios.findByEventoId(solicitud.getEventoId());
        int pendientes = 0;
        int enviados = 0;
        int fallidos = 0;
        int noConfigurados = 0;
        String ultimoError = null;
        for (EnvioDbo envio : listaEnvios) {
            switch (envio.getEstado()) {
                case "ENVIADO" -> enviados++;
                case "FALLIDO" -> {
                    fallidos++;
                    if (ultimoError == null && envio.getUltimoError() != null) {
                        ultimoError = saneado(envio.getUltimoError());
                    }
                }
                case "NO_CONFIGURADO" -> noConfigurados++;
                default -> pendientes++;
            }
        }
        int total = listaEnvios.size();
        String estado;
        if (total == 0) {
            estado = "PENDIENTE";
        } else if (enviados == total) {
            estado = "ENVIADO";
        } else if (noConfigurados == total) {
            estado = "NO_CONFIGURADO";
        } else if (fallidos > 0 && pendientes == 0) {
            estado = "FALLIDO";
        } else {
            estado = "PENDIENTE";
        }
        return new SolicitudDto(solicitud.getId(), solicitud.getOrigenApp(),
                solicitud.getPlantillaCodigo(), estado, solicitud.getCreadoEn(),
                solicitud.getActualizadoEn(), total,
                new ResumenEnvios(total, pendientes, enviados, fallidos, noConfigurados),
                ultimoError);
    }

    private String validarClave(String clave) {
        if (clave == null || clave.isBlank()) {
            throw new IllegalArgumentException("Falta la cabecera Idempotency-Key");
        }
        String limpia = clave.trim();
        if (limpia.length() > MAX_CLAVE_IDEMPOTENCIA) {
            throw new IllegalArgumentException("Idempotency-Key demasiado larga (max. "
                    + MAX_CLAVE_IDEMPOTENCIA + ")");
        }
        return limpia;
    }

    private List<String> validarDestinatarios(List<String> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            throw new IllegalArgumentException("Indica al menos un destinatario");
        }
        if (destinatarios.size() > maxDestinatarios) {
            throw new IllegalArgumentException("Demasiados destinatarios (max. " + maxDestinatarios + ")");
        }
        List<String> resultado = new ArrayList<>();
        for (String destino : destinatarios) {
            if (destino == null || !EMAIL.matcher(destino.trim()).matches()) {
                throw new IllegalArgumentException("Direccion de correo no valida: " + destino);
            }
            String limpio = destino.trim().toLowerCase();
            if (!resultado.contains(limpio)) {
                resultado.add(limpio);
            }
        }
        return resultado;
    }

    private Map<String, String> validarVariables(Map<String, String> variables, Plantilla plantilla) {
        Map<String, String> resultado = new LinkedHashMap<>();
        if (variables == null || variables.isEmpty()) {
            return resultado;
        }
        int total = 0;
        for (Map.Entry<String, String> entrada : variables.entrySet()) {
            if (!plantilla.variablesAdmitidas().contains(entrada.getKey())) {
                throw new IllegalArgumentException("Variable no admitida por la plantilla: "
                        + entrada.getKey());
            }
            String valor = entrada.getValue() == null ? "" : entrada.getValue();
            if (valor.length() > MAX_LONGITUD_VARIABLE) {
                throw new IllegalArgumentException("La variable " + entrada.getKey()
                        + " supera el maximo de " + MAX_LONGITUD_VARIABLE + " caracteres");
            }
            total += valor.length();
            // Sin saltos de linea: el valor nunca puede falsificar cabeceras.
            resultado.put(entrada.getKey(), valor.replaceAll("[\\r\\n]+", " ").trim());
        }
        if (total > MAX_TOTAL_VARIABLES) {
            throw new IllegalArgumentException("El total de variables supera "
                    + MAX_TOTAL_VARIABLES + " caracteres");
        }
        return resultado;
    }

    private String contenidoHash(App origen, String plantilla, List<String> destinos,
                                 Map<String, String> variables) {
        StringBuilder canonico = new StringBuilder();
        canonico.append(origen.name()).append('|')
                .append(plantilla.trim().toLowerCase()).append('|')
                .append(String.join(",", destinos.stream().sorted().toList())).append('|');
        new TreeMap<>(variables).forEach((k, v) -> canonico.append(k).append('=').append(v).append('&'));
        return PasswordHasher.hash(canonico.toString());
    }

    private String aJson(Object valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("No se ha podido serializar la solicitud", e);
        }
    }

    private static String saneado(String error) {
        String limpio = error.replaceAll("[\\r\\n]+", " ").trim();
        return limpio.substring(0, Math.min(limpio.length(), 200));
    }
}
