package com.somacyl.vegapunk.application.admin;

import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema;
import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema.Aplicacion;
import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema.Error;
import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema.Migracion;
import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema.Postgres;
import com.somacyl.vegapunk.application.admin.dto.EstadoEcosistema.ResumenUsuarios;
import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estado real del ecosistema para el dashboard de Egghead.
 *
 * <p>Las comprobaciones de disponibilidad son de verdad: no se infiere la
 * salud a partir de un 401.</p>
 *
 * <ul>
 *   <li><b>PostgreSQL</b>: consulta JDBC directa (version y esquemas).</li>
 *   <li><b>Proceso</b>: peticion HTTP a una ruta inexistente. Cualquier
 *       respuesta (404, 405, 401...) demuestra que el proceso sirve; si no hay
 *       respuesta, la aplicacion esta {@code DOWN}.</li>
 *   <li><b>Base de datos de cada aplicacion</b>: endpoint barato que consulta
 *       la BD. 200 = verificada. 401/403 = no verificada (se degrada, no se
 *       da por buena). 5xx = error.</li>
 * </ul>
 *
 * <p>Solo la plataforma ({@code EGGHEAD_ADMIN}) puede consultar este estado.</p>
 *
 * <p>Los historiales de Franky y Robin se leen con una fuente de datos
 * secundaria de solo lectura ({@code monitorDataSource}) si esta activada
 * ({@code egghead.monitor.db.enabled=true}); requiere el rol
 * {@code egghead_monitor} de {@code deploy/sql/04_egghead_monitor.sql}.
 * Por defecto esta apagada y esos historiales se declaran sin permiso.</p>
 */
@Service
public class EstadoEcosistemaService {

    /** Tamaño maximo de la ventana de errores recordados. */
    private static final int MAX_ERRORES = 20;

    private static final Pattern IDENTIFICADOR = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final Pattern VERSION_MIGRACION = Pattern.compile("^V(.+?)__.*\\.sql$");

    private final DataSource dataSource;
    /** Secundaria de solo lectura para historiales ajenos; {@code null} si esta apagada. */
    private final DataSource monitorDataSource;
    private final UsuarioRepository usuarios;
    private final ObjectProvider<NotificacionesEventosService> eventosProvider;
    /** Ultimo estado observado por aplicacion, para avisar solo en transiciones. */
    private final Map<String, String> ultimoEstadoPorApp = new ConcurrentHashMap<>();

    @Value("${egghead.monitor.url.vegapunk:http://localhost:8080}") private String urlVegapunk;
    @Value("${egghead.monitor.url.franky:http://localhost:8082}") private String urlFranky;
    @Value("${egghead.monitor.url.robin:http://localhost:8081}") private String urlRobin;
    @Value("${egghead.monitor.sonda.proceso:/api/v1/egghead-sonda}") private String sondaProceso;
    @Value("${egghead.monitor.sonda.franky:/api/v1/centros}") private String sondaFranky;
    @Value("${egghead.monitor.sonda.robin:/api/parametros}") private String sondaRobin;
    @Value("${egghead.monitor.historial.vegapunk:flyway_schema_history}") private String historialVegapunk;
    @Value("${egghead.monitor.historial.franky:franky.flyway_schema_history_franky}") private String historialFranky;
    @Value("${egghead.monitor.historial.robin:robin.flyway_schema_history_robin}") private String historialRobin;
    @Value("${spring.flyway.default-schema:}") private String schemaPropio;
    @Value("${egghead.monitor.timeout-ms:3000}") private long timeoutMs;

    private RestTemplate sonda;
    private final Deque<Error> errores = new ConcurrentLinkedDeque<>();

    public EstadoEcosistemaService(DataSource dataSource, UsuarioRepository usuarios,
                                   @Qualifier("monitorDataSource") ObjectProvider<DataSource> monitorDataSource,
                                   ObjectProvider<NotificacionesEventosService> eventosProvider) {
        this.dataSource = dataSource;
        this.usuarios = usuarios;
        // Bean opcional: sin el rol egghead_monitor se usa la fuente principal
        // y los historiales de Franky/Robin se clasifican sin permiso.
        this.monitorDataSource = monitorDataSource == null ? null : monitorDataSource.getIfAvailable();
        this.eventosProvider = eventosProvider;
    }

    @PostConstruct
    void configurarSonda() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.sonda = new RestTemplate(factory);
    }

    public EstadoEcosistema estado(Sesion sesion) {
        exigirPlataforma(sesion);

        Postgres postgres = comprobarPostgres();
        List<Aplicacion> aplicaciones = List.of(
                sondaAplicacion("VEGAPUNK", "Vegapunk", urlVegapunk, null, postgres),
                sondaAplicacion("FRANKY", "Franky", urlFranky, sondaFranky, postgres),
                sondaAplicacion("ROBIN", "Robin", urlRobin, sondaRobin, postgres));

        List<Migracion> migraciones = List.of(
                migracion("VEGAPUNK", historialVegapunk, true),
                migracion("FRANKY", historialFranky, false),
                migracion("ROBIN", historialRobin, false));

        List<Usuario> todos = usuarios.listarTodos();
        int activos = (int) todos.stream().filter(Usuario::isActivo).count();

        notificarTransiciones(aplicaciones, migraciones);

        return new EstadoEcosistema(
                Instant.now(),
                postgres,
                aplicaciones,
                new ResumenUsuarios(activos, todos.size()),
                migraciones,
                List.copyOf(errores));
    }

    // ------------------------------------------------------------------
    // PostgreSQL
    // ------------------------------------------------------------------

    private Postgres comprobarPostgres() {
        long inicio = System.nanoTime();
        try (Connection conexion = dataSource.getConnection()) {
            String version = leerVersion(conexion);
            List<String> esquemas = leerEsquemas(conexion);
            limpiarErroresDe("POSTGRES");
            return new Postgres("UP", version, esquemas, transcurridos(inicio), null);
        } catch (SQLException e) {
            String mensaje = resumir(e);
            registrarError("POSTGRES", mensaje);
            return new Postgres("DOWN", null, List.of(), transcurridos(inicio), mensaje);
        }
    }

    /** PostgreSQL expone {@code version()}; otros motores usan su propia funcion. */
    private String leerVersion(Connection conexion) {
        for (String sql : new String[]{"SELECT version()", "SELECT H2VERSION()"}) {
            try (Statement st = conexion.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            } catch (SQLException ignorada) {
                // Se prueba la siguiente variante.
            }
        }
        return null;
    }

    /**
     * Esquemas visibles. Se usa {@code pg_namespace} (legible por cualquier
     * rol, a diferencia de {@code information_schema}) con respaldo para otros
     * motores.
     */
    private List<String> leerEsquemas(Connection conexion) {
        List<String> esquemas = new ArrayList<>();
        String[] consultas = {
                "SELECT nspname FROM pg_namespace ORDER BY nspname",
                "SELECT schema_name FROM information_schema.schemata ORDER BY schema_name"};
        for (String sql : consultas) {
            try (Statement st = conexion.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    String nombre = rs.getString(1);
                    if (!nombre.startsWith("pg_") && !nombre.startsWith("SYSTEM")
                            && !"information_schema".equalsIgnoreCase(nombre)) {
                        esquemas.add(nombre);
                    }
                }
                return esquemas;
            } catch (SQLException ignorada) {
                // Se prueba la consulta siguiente.
            }
        }
        return esquemas;
    }

    // ------------------------------------------------------------------
    // Sondas de aplicacion
    // ------------------------------------------------------------------

    /**
     * @param rutaDatos ruta que consulta base de datos; {@code null} para la
     *     propia aplicacion, cuya BD ya se ha comprobado en {@code postgres}.
     */
    private Aplicacion sondaAplicacion(String id, String nombre, String url, String rutaDatos,
                                       Postgres postgres) {
        String base = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        Instant ahora = Instant.now();

        // 1) Proceso: cualquier respuesta HTTP significa que sirve.
        long inicioProceso = System.nanoTime();
        int statusProceso;
        try {
            statusProceso = get(base + sondaProceso);
        } catch (RestClientException e) {
            String mensaje = resumir(e);
            registrarError(id, "Sin respuesta HTTP: " + mensaje);
            return new Aplicacion(id, nombre, base, "DOWN", "NO_VERIFICADA",
                    transcurridos(inicioProceso), transcurridos(inicioProceso), ahora, mensaje);
        }
        long latenciaProceso = transcurridos(inicioProceso);
        if (statusProceso >= 500) {
            registrarError(id, "El proceso devolvio " + statusProceso);
            return new Aplicacion(id, nombre, base, "DEGRADADO", "ERROR",
                    latenciaProceso, latenciaProceso, ahora, "HTTP " + statusProceso);
        }

        // 2) Base de datos de la aplicacion.
        long inicioDatos = System.nanoTime();
        String verificacion;
        String errorDatos = null;
        if (rutaDatos == null) {
            boolean ok = "UP".equals(postgres.estado());
            verificacion = ok ? "VERIFICADA" : "ERROR";
            errorDatos = ok ? null : "PostgreSQL no responde";
        } else {
            try {
                int statusDatos = get(base + rutaDatos);
                if (statusDatos == 200) {
                    verificacion = "VERIFICADA";
                } else if (statusDatos >= 500) {
                    verificacion = "ERROR";
                    errorDatos = "HTTP " + statusDatos;
                    registrarError(id, "Comprobacion de BD devolvio " + statusDatos);
                } else {
                    // 401/403/404: la aplicacion responde pero no se puede
                    // verificar la BD. No se da la salud por buena.
                    verificacion = "NO_VERIFICADA";
                    errorDatos = "HTTP " + statusDatos;
                }
            } catch (RestClientException e) {
                verificacion = "ERROR";
                errorDatos = resumir(e);
                registrarError(id, "Fallo en la comprobacion de BD: " + errorDatos);
            }
        }
        long latencia = transcurridos(inicioDatos) + latenciaProceso;

        String estado = "VERIFICADA".equals(verificacion) ? "UP" : "DEGRADADO";
        return new Aplicacion(id, nombre, base, estado, verificacion,
                latencia, latenciaProceso, ahora, errorDatos);
    }

    private int get(String url) {
        try {
            return sonda.getForEntity(url, String.class).getStatusCode().value();
        } catch (HttpStatusCodeException e) {
            // Hay respuesta HTTP: el proceso esta vivo aunque el codigo no sea 2xx.
            return e.getStatusCode().value();
        }
    }

    // ------------------------------------------------------------------
    // Migraciones
    // ------------------------------------------------------------------

    private Migracion migracion(String app, String tabla, boolean propios) {
        String tablaValida;
        try {
            tablaValida = calificar(tabla);
        } catch (IllegalArgumentException e) {
            return new Migracion(app, "ERROR", null, null, null, null, e.getMessage());
        }

        String sql = "SELECT version, success FROM " + tablaValida + " ORDER BY installed_rank ASC";
        // Vegapunk lee su historial con la fuente principal. Franky y Robin solo
        // si la secundaria de monitorizacion esta activada (fase 5); si no, se
        // intenta con la principal y el error se clasifica SIN_PERMISO.
        DataSource origen = (propios || monitorDataSource == null) ? dataSource : monitorDataSource;
        try (Connection conexion = origen.getConnection();
             Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            Set<String> versiones = new HashSet<>();
            int aplicadas = 0;
            int fallos = 0;
            String ultima = null;
            while (rs.next()) {
                String version = rs.getString(1);
                boolean exito = rs.getBoolean(2);
                if (exito) {
                    // Solo cuentan las aplicadas con exito: una fallida sigue
                    // pendiente y el dashboard debe reflejarlo.
                    versiones.add(version);
                    aplicadas++;
                    ultima = version;
                } else {
                    fallos++;
                }
            }
            // Solo Vegapunk conoce sus propios ficheros; para Franky y Robin
            // `pendientes` queda sin definir porque no se pueden contar aqui.
            Integer pendientes = propios ? pendientesPropios(versiones) : null;
            String estado;
            String mensaje;
            if (fallos > 0) {
                estado = "CON_FALLOS";
                mensaje = fallos + " migracion(es) con error";
                if (pendientes != null && pendientes > 0) {
                    mensaje += " y " + pendientes + " sin aplicar";
                }
            } else if (pendientes != null && pendientes > 0) {
                estado = "CON_PENDIENTES";
                mensaje = pendientes + " migracion(es) sin aplicar";
            } else {
                estado = "OK";
                mensaje = null;
            }
            return new Migracion(app, estado, ultima, aplicadas, fallos, pendientes, mensaje);
        } catch (SQLException e) {
            return new Migracion(app, clasificar(e), null, null, null, null, resumir(e));
        }
    }

    /** Migraciones del classpath cuya version no esta en el historial. */
    private int pendientesPropios(Set<String> aplicadas) {
        try {
            Resource[] recursos = new PathMatchingResourcePatternResolver()
                    .getResources("classpath:db/migration/*.sql");
            int pendientes = 0;
            for (Resource recurso : recursos) {
                Matcher m = VERSION_MIGRACION.matcher(recurso.getFilename() == null ? "" : recurso.getFilename());
                if (m.matches() && !aplicadas.contains(m.group(1))) {
                    pendientes++;
                }
            }
            return pendientes;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Añade el schema del propio perfil si el nombre no viene ya cualificado.
     * Se validan los identificadores: la configuracion no puede introducir SQL.
     */
    private String calificar(String tabla) {
        String completa = tabla;
        if (tabla.indexOf('.') < 0 && schemaPropio != null && !schemaPropio.isBlank()) {
            completa = schemaPropio + "." + tabla;
        }
        for (String parte : completa.split("\\.")) {
            if (!IDENTIFICADOR.matcher(parte).matches()) {
                throw new IllegalArgumentException("Nombre de historial no valido: " + tabla);
            }
        }
        return completa;
    }

    private String clasificar(SQLException e) {
        String mensaje = resumir(e).toLowerCase(Locale.ROOT);
        if (mensaje.contains("denegado") || mensaje.contains("denied") || mensaje.contains("permission")) {
            return "SIN_PERMISO";
        }
        if (mensaje.contains("does not exist") || mensaje.contains("no existe")
                || mensaje.contains("not found")) {
            return "NO_DISPONIBLE";
        }
        return "ERROR";
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    /**
     * Avisos de monitorizacion solo en transiciones de estado (evita un correo
     * por cada consulta del dashboard) y ante migraciones en error.
     */
    private void notificarTransiciones(List<Aplicacion> aplicaciones, List<Migracion> migraciones) {
        var eventos = eventosProvider == null ? null : eventosProvider.getIfAvailable();
        if (eventos == null) {
            return;
        }
        try {
            for (Aplicacion app : aplicaciones) {
                String anterior = ultimoEstadoPorApp.put(app.id(), app.estado());
                if (anterior == null || anterior.equals(app.estado())) {
                    continue;
                }
                if ("DOWN".equals(app.estado())) {
                    eventos.publicar("PLATAFORMA", "APLICACION_CAIDA", "CRITICAL", app.id(),
                            "Aplicacion no disponible",
                            "La aplicacion " + app.nombre() + " (" + app.url() + ") no responde. "
                                    + (app.ultimoError() == null ? "" : "Detalle: " + app.ultimoError()),
                            "monitorizacion", app.id(), "app-caida:" + app.id());
                } else if ("DEGRADADO".equals(app.estado())) {
                    eventos.publicar("PLATAFORMA", "APLICACION_DEGRADADA", "WARNING", app.id(),
                            "Aplicacion degradada",
                            "La aplicacion " + app.nombre() + " responde pero su base de datos "
                                    + "no se ha podido verificar (" + app.verificacionBaseDatos() + ").",
                            "monitorizacion", app.id(), "app-degradada:" + app.id());
                } else if ("UP".equals(app.estado())) {
                    eventos.publicar("PLATAFORMA", "APLICACION_RECUPERADA", "INFO", app.id(),
                            "Aplicacion recuperada",
                            "La aplicacion " + app.nombre() + " vuelve a estar disponible "
                                    + "con su base de datos verificada.",
                            "monitorizacion", app.id(), null);
                }
            }
            for (Migracion migracion : migraciones) {
                if ("ERROR".equals(migracion.estado()) || "CON_FALLOS".equals(migracion.estado())) {
                    eventos.publicar("PLATAFORMA", "MIGRACION_ERROR", "ERROR", migracion.app(),
                            "Fallo de migracion en " + migracion.app(),
                            "Se ha detectado un error en las migraciones de " + migracion.app()
                                    + ". Estado: " + migracion.estado()
                                    + ". Ultima migracion correcta: "
                                    + (migracion.ultimaAplicada() == null ? "ninguna" : migracion.ultimaAplicada())
                                    + ". " + (migracion.mensaje() == null ? "" : migracion.mensaje()),
                            "monitorizacion", migracion.app(),
                            "migracion:" + migracion.app() + ":" + migracion.estado());
                }
            }
        } catch (RuntimeException ignorada) {
            // Nunca romper la consulta de estado por un aviso.
        }
    }

    private void exigirPlataforma(Sesion sesion) {
        if (sesion.esPlataforma()) {
            return;
        }
        throw new AutorizacionDenegadaException(
                "El estado del ecosistema solo lo consulta la plataforma; la sesion "
                        + sesion.descripcion() + " no es de plataforma");
    }

    private void registrarError(String origen, String mensaje) {
        Error ultimo = errores.peekFirst();
        if (ultimo != null && ultimo.origen().equals(origen) && ultimo.mensaje().equals(mensaje)) {
            errores.pollFirst();
        }
        errores.addFirst(new Error(Instant.now(), origen, mensaje));
        while (errores.size() > MAX_ERRORES) {
            errores.pollLast();
        }
    }

    private void limpiarErroresDe(String origen) {
        errores.removeIf(e -> e.origen().equals(origen));
    }

    private long transcurridos(long inicioNanos) {
        return (System.nanoTime() - inicioNanos) / 1_000_000L;
    }

    private String resumir(Exception e) {
        String mensaje = e.getMessage();
        if (mensaje == null || mensaje.isBlank()) {
            mensaje = e.getClass().getSimpleName();
        }
        int salto = mensaje.indexOf('\n');
        return salto > 0 ? mensaje.substring(0, salto) : mensaje;
    }
}
