package com.somacyl.vegapunk.application.seguridad;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.CredencialTecnicaDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.CredencialTecnicaJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Credenciales tecnicas de las aplicaciones para el servicio central de correo.
 *
 * <p>La credencial es independiente de las sesiones de usuario: viaja en la
 * cabecera {@code X-Api-Key: <identificador>.<secreto>}, el secreto tiene 256
 * bits de entropia y en BD solo se guarda su hash SHA-256. La aplicacion de
 * origen se deriva siempre de la credencial validada, nunca de un {@code app}
 * enviado por el cliente. Solo la plataforma crea, rota y revoca credenciales.</p>
 */
@Service
public class CredencialesTecnicasService {

    public static final Set<String> AMBITOS_VALIDOS = Set.of("CORREO_ENVIAR", "CORREO_CONSULTAR");

    private static final int ULTIMO_USO_MINUTOS = 5;

    public record CredencialValidada(Long id, App app, String identificador, Set<String> ambitos) {
    }

    public record CredencialDto(Long id, String app, String identificador, List<String> ambitos,
                                boolean activo, boolean revocado, String creadoPorUsername,
                                LocalDateTime creadoEn, LocalDateTime expiraEn,
                                LocalDateTime ultimoUsoEn) {
    }

    /** Se devuelve una sola vez, en la creacion/rotacion. Nunca contiene el hash. */
    public record CredencialCreadaDto(CredencialDto credencial, String secreto) {
    }

    private final CredencialTecnicaJpaRepository credenciales;
    private final AuditoriaService auditoria;
    private final NotificacionesEventosService eventos;
    private final SecureRandom aleatorio = new SecureRandom();

    public CredencialesTecnicasService(CredencialTecnicaJpaRepository credenciales,
                                       AuditoriaService auditoria,
                                       NotificacionesEventosService eventos) {
        this.credenciales = credenciales;
        this.auditoria = auditoria;
        this.eventos = eventos;
    }

    // ------------------------------------------------------------------
    // Administracion (solo plataforma)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CredencialDto> listar(Sesion sesion, App app) {
        exigirPlataforma(sesion);
        List<CredencialTecnicaDbo> lista = app == null
                ? java.util.Arrays.stream(App.values())
                        .flatMap(a -> credenciales.findByAppOrderByCreadoEnDesc(a).stream()).toList()
                : credenciales.findByAppOrderByCreadoEnDesc(app);
        return lista.stream().map(this::aDto).toList();
    }

    @Transactional
    public CredencialCreadaDto crear(Sesion sesion, App app, List<String> ambitos,
                                     LocalDateTime expiraEn) {
        exigirPlataforma(sesion);
        Set<String> ambitosOk = validarAmbitos(ambitos);
        if (expiraEn != null && expiraEn.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("La fecha de caducidad debe ser futura");
        }
        String secreto = generarSecreto();
        CredencialTecnicaDbo dbo = new CredencialTecnicaDbo();
        dbo.setApp(app);
        dbo.setIdentificador(generarIdentificador(app));
        dbo.setSecretoHash(PasswordHasher.hash(secreto));
        dbo.setAmbitos(String.join(",", ambitosOk));
        dbo.setActivo(true);
        dbo.setCreadoPorUsuarioId(sesion.usuarioId());
        dbo.setCreadoPorUsername(sesion.username());
        dbo.setCreadoEn(LocalDateTime.now());
        dbo.setExpiraEn(expiraEn);
        CredencialTecnicaDbo guardado = credenciales.save(dbo);

        auditoria.registrar(sesion, "CREDENCIAL_TECNICA_CREADA", "credencial_tecnica",
                guardado.getIdentificador(), app,
                "Credencial tecnica creada para " + app + " (" + String.join(",", ambitosOk) + ")");
        avisar(sesion, "CREDENCIAL_TECNICA_CREADA", "INFO", app,
                "Credencial tecnica creada", "Se ha creado una credencial tecnica para "
                        + app + " con ambitos " + String.join(",", ambitosOk) + ".",
                guardado.getIdentificador());
        return new CredencialCreadaDto(aDto(guardado), secreto);
    }

    @Transactional
    public CredencialCreadaDto rotar(Sesion sesion, Long id) {
        exigirPlataforma(sesion);
        CredencialTecnicaDbo dbo = buscar(id);
        if (dbo.getRevocadoEn() != null) {
            throw new IllegalStateException("La credencial esta revocada; cree una nueva");
        }
        String secreto = generarSecreto();
        dbo.setSecretoHash(PasswordHasher.hash(secreto));
        CredencialTecnicaDbo guardado = credenciales.save(dbo);
        auditoria.registrar(sesion, "CREDENCIAL_TECNICA_ROTADA", "credencial_tecnica",
                guardado.getIdentificador(), guardado.getApp(),
                "Secreto rotado para la credencial de " + guardado.getApp());
        avisar(sesion, "CREDENCIAL_TECNICA_ROTADA", "WARNING", guardado.getApp(),
                "Credencial tecnica rotada", "Se ha rotado el secreto de la credencial "
                        + guardado.getIdentificador() + " (" + guardado.getApp()
                        + "). El secreto anterior ya no es valido.",
                guardado.getIdentificador());
        return new CredencialCreadaDto(aDto(guardado), secreto);
    }

    @Transactional
    public CredencialDto revocar(Sesion sesion, Long id) {
        exigirPlataforma(sesion);
        CredencialTecnicaDbo dbo = buscar(id);
        CredencialTecnicaDbo guardado;
        if (dbo.getRevocadoEn() == null) {
            dbo.setActivo(false);
            dbo.setRevocadoEn(LocalDateTime.now());
            guardado = credenciales.save(dbo);
            auditoria.registrar(sesion, "CREDENCIAL_TECNICA_REVOCADA", "credencial_tecnica",
                    guardado.getIdentificador(), guardado.getApp(),
                    "Credencial tecnica de " + guardado.getApp() + " revocada");
            avisar(sesion, "CREDENCIAL_TECNICA_REVOCADA", "WARNING", guardado.getApp(),
                    "Credencial tecnica revocada", "Se ha revocado la credencial "
                            + guardado.getIdentificador() + " (" + guardado.getApp() + ").",
                    guardado.getIdentificador());
        } else {
            guardado = dbo;
        }
        return aDto(guardado);
    }

    // ------------------------------------------------------------------
    // Validacion (autenticacion tecnica)
    // ------------------------------------------------------------------

    /**
     * Valida identificador+secreto. La aplicacion devuelta es la de la
     * credencial en BD, nunca una enviada por el cliente.
     *
     * @throws CredencialInvalidaException si no existe, esta revocada/caducada o el secreto no coincide (401)
     */
    @Transactional
    public CredencialValidada validar(String identificador, String secreto) {
        if (identificador == null || identificador.isBlank() || secreto == null || secreto.isBlank()) {
            throw new CredencialInvalidaException();
        }
        CredencialTecnicaDbo dbo = credenciales.findByIdentificador(identificador.trim())
                .orElseThrow(CredencialInvalidaException::new);
        if (!dbo.isActivo() || dbo.getRevocadoEn() != null
                || (dbo.getExpiraEn() != null && dbo.getExpiraEn().isBefore(LocalDateTime.now()))) {
            throw new CredencialInvalidaException();
        }
        byte[] esperado = PasswordHasher.hash(secreto).getBytes(StandardCharsets.UTF_8);
        byte[] almacenado = dbo.getSecretoHash().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(esperado, almacenado)) {
            throw new CredencialInvalidaException();
        }
        registrarUso(dbo);
        return new CredencialValidada(dbo.getId(), dbo.getApp(), dbo.getIdentificador(),
                parsearAmbitos(dbo.getAmbitos()));
    }

    /**
     * Como {@link #validar} y ademas exige un ambito tecnico concreto.
     *
     * @throws AutorizacionDenegadaException si la credencial no tiene el ambito (403)
     */
    @Transactional
    public CredencialValidada validarConAmbito(String identificador, String secreto, String ambito) {
        CredencialValidada validada = validar(identificador, secreto);
        exigirAmbito(validada, ambito);
        return validada;
    }

    public static void exigirAmbito(CredencialValidada credencial, String ambito) {
        if (credencial == null || !credencial.ambitos().contains(ambito)) {
            throw new AutorizacionDenegadaException("La credencial tecnica "
                    + (credencial == null ? "no autenticada" : credencial.identificador())
                    + " no tiene el ambito " + ambito);
        }
    }

    // ------------------------------------------------------------------

    private void registrarUso(CredencialTecnicaDbo dbo) {
        LocalDateTime ahora = LocalDateTime.now();
        if (dbo.getUltimoUsoEn() == null || dbo.getUltimoUsoEn().isBefore(ahora.minusMinutes(ULTIMO_USO_MINUTOS))) {
            dbo.setUltimoUsoEn(ahora);
            credenciales.save(dbo);
        }
    }

    private Set<String> validarAmbitos(List<String> ambitos) {
        if (ambitos == null || ambitos.isEmpty()) {
            throw new IllegalArgumentException("Selecciona al menos un ambito tecnico");
        }
        Set<String> resultado = new java.util.LinkedHashSet<>();
        for (String ambito : ambitos) {
            String normalizado = ambito == null ? "" : ambito.trim().toUpperCase();
            if (!AMBITOS_VALIDOS.contains(normalizado)) {
                throw new IllegalArgumentException("Ambito tecnico no valido: " + ambito
                        + " (validos: " + String.join(", ", AMBITOS_VALIDOS) + ")");
            }
            resultado.add(normalizado);
        }
        return resultado;
    }

    private static Set<String> parsearAmbitos(String almacenados) {
        if (almacenados == null || almacenados.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(almacenados.split(","))
                .map(String::trim).filter(s -> !s.isBlank())
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    private String generarSecreto() {
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String generarIdentificador(App app) {
        String base = app.name().toLowerCase() + "-" + UUID.randomUUID().toString().substring(0, 8);
        String candidato = base;
        int sufijo = 2;
        while (credenciales.existsByIdentificador(candidato)) {
            candidato = base + "-" + sufijo++;
        }
        return candidato;
    }

    private void exigirPlataforma(Sesion sesion) {
        if (!sesion.esPlataforma()) {
            throw new AutorizacionDenegadaException("La sesion " + sesion.descripcion()
                    + " no es de plataforma; las credenciales tecnicas las gestiona Egghead");
        }
    }

    private void avisar(Sesion sesion, String tipo, String severidad, App app,
                        String titulo, String descripcion, String afectado) {
        try {
            eventos.publicar("SEGURIDAD", tipo, severidad, app.name(), titulo, descripcion,
                    sesion == null ? null : sesion.username(), afectado, null);
        } catch (RuntimeException ignorada) {
            // Notificar nunca debe romper la operacion administrativa.
        }
    }

    private CredencialTecnicaDbo buscar(Long id) {
        return credenciales.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Credencial tecnica no encontrada"));
    }

    private CredencialDto aDto(CredencialTecnicaDbo dbo) {
        return new CredencialDto(dbo.getId(), dbo.getApp().name(), dbo.getIdentificador(),
                List.copyOf(parsearAmbitos(dbo.getAmbitos())), dbo.isActivo(),
                dbo.getRevocadoEn() != null, dbo.getCreadoPorUsername(), dbo.getCreadoEn(),
                dbo.getExpiraEn(), dbo.getUltimoUsoEn());
    }
}
