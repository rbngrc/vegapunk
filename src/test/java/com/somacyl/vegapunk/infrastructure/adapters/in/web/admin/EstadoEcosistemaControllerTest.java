package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenJpaRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Comprobaciones reales de disponibilidad del ecosistema.
 *
 * <p>Se levanta un servidor HTTP controlado para demostrar que un 401 no se
 * confunde con salud completa: Robin responde 401 en la sonda de base de datos
 * y por eso queda DEGRADADO / NO_VERIFICADA, no UP.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-estado;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class EstadoEcosistemaControllerTest {

    private static final String PASSWORD = "clave-secreta-1";

    private static HttpServer servidor;
    private static int puertoVivo;
    private static int puertoCerrado;

    @DynamicPropertySource
    static void configurarSondas(DynamicPropertyRegistry registry) throws IOException {
        // Servidor vivo: Franky y Robin responden; Vegapunk apunta a un puerto
        // cerrado para comprobar la deteccion de DOWN.
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/", exchange -> {
            String ruta = exchange.getRequestURI().getPath();
            int status;
            if ("/api/v1/centros".equals(ruta)) {
                status = 200;
            } else if ("/api/parametros".equals(ruta)) {
                status = 401;
            } else {
                status = 404;
            }
            byte[] cuerpo = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(status, cuerpo.length);
            exchange.getResponseBody().write(cuerpo);
            exchange.close();
        });
        servidor.start();
        puertoVivo = servidor.getAddress().getPort();

        HttpServer efimero = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        puertoCerrado = efimero.getAddress().getPort();
        efimero.stop(0);

        registry.add("egghead.monitor.url.vegapunk", () -> "http://localhost:" + puertoCerrado);
        registry.add("egghead.monitor.url.franky", () -> "http://localhost:" + puertoVivo);
        registry.add("egghead.monitor.url.robin", () -> "http://localhost:" + puertoVivo);
    }

    @AfterAll
    static void pararServidor() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private AuthTokenJpaRepository tokens;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        tokens.deleteAll();
        usuarios.listarTodos().forEach(u -> usuarios.eliminar(u.getId()));
        usuarios.guardar(Usuario.crearNuevo("plat", "plat@egghead.test", hash(PASSWORD),
                "Plata", "", Rol.EGGHEAD_ADMIN, App.EGGHEAD));
        usuarios.guardar(Usuario.crearNuevo("adminf", "adminf@franky.test", hash(PASSWORD),
                "Admin", "Franky", Rol.ADMIN_GENERAL, App.FRANKY));

        jdbc.execute("DROP TABLE IF EXISTS flyway_schema_history");
        jdbc.execute("CREATE TABLE flyway_schema_history ("
                + "installed_rank INT PRIMARY KEY, version VARCHAR(50), "
                + "description VARCHAR(200), success BOOLEAN)");
        jdbc.update("INSERT INTO flyway_schema_history VALUES "
                + "(1,'202610060001','create usuarios',TRUE),"
                + "(2,'202611160008','auth tokens',TRUE),"
                + "(3,'202611160009','alcance',TRUE),"
                + "(4,'202611160010','seed robin',FALSE)");
    }

    // ------------------------------------------------------------------
    // Autorizacion
    // ------------------------------------------------------------------

    @Test
    void sinSesionResponde401() throws Exception {
        mvc.perform(get("/api/v1/admin/status")).andExpect(status().isUnauthorized());
    }

    @Test
    void soloLaPlataformaConsultaElEstado() throws Exception {
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("adminf")))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // Comprobaciones reales
    // ------------------------------------------------------------------

    @Test
    void laPlataformaObtieneElEstadoDelEcosistema() throws Exception {
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aplicaciones.length()").value(3))
                .andExpect(jsonPath("$.usuarios.activos").value(2))
                .andExpect(jsonPath("$.usuarios.totales").value(2));
    }

    @Test
    void elProcesoQueNoRespondeSeMarcaDown() throws Exception {
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aplicaciones[0].id").value("VEGAPUNK"))
                .andExpect(jsonPath("$.aplicaciones[0].estado").value("DOWN"));
    }

    @Test
    void frankyRespondeYSuBaseDeDatosSeVerifica() throws Exception {
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aplicaciones[1].id").value("FRANKY"))
                .andExpect(jsonPath("$.aplicaciones[1].estado").value("UP"))
                .andExpect(jsonPath("$.aplicaciones[1].verificacionBaseDatos").value("VERIFICADA"));
    }

    /** Requisito: un 401 NO equivale a una comprobacion completa de salud. */
    @Test
    void un401EnLaSondaDeBdNoEsDisponibilidadCompleta() throws Exception {
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aplicaciones[2].id").value("ROBIN"))
                .andExpect(jsonPath("$.aplicaciones[2].estado").value("DEGRADADO"))
                .andExpect(jsonPath("$.aplicaciones[2].verificacionBaseDatos").value("NO_VERIFICADA"))
                .andExpect(jsonPath("$.aplicaciones[2].ultimoError").value("HTTP 401"));
    }

    @Test
    void elProcesoVivoNoSeDaPorCaidoAunqueLaBdFalle() throws Exception {
        // La sonda de proceso responde 404: el proceso esta vivo, y eso se
        // refleja en la latencia aunque la BD no se haya podido verificar.
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aplicaciones[2].latenciaProcesoMs").isNumber())
                .andExpect(jsonPath("$.aplicaciones[2].estado").value("DEGRADADO"));
    }

    @Test
    void postgresRespondeYSusEsquemasSonVisibles() throws Exception {
        MvcResult resultado = mvc.perform(get("/api/v1/admin/status")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postgres.estado").value("UP"))
                .andReturn();

        JsonNode json = objectMapper.readTree(resultado.getResponse().getContentAsString());
        JsonNode esquemas = json.get("postgres").get("schemas");
        boolean publico = false;
        for (JsonNode esquema : esquemas) {
            if ("PUBLIC".equalsIgnoreCase(esquema.asText())) {
                publico = true;
            }
        }
        org.assertj.core.api.Assertions.assertThat(publico)
                .as("el schema PUBLIC debe ser visible: %s", esquemas)
                .isTrue();
    }

    // ------------------------------------------------------------------
    // Migraciones
    // ------------------------------------------------------------------

    @Test
    void lasMigracionesDeVegapunkSeLeenDelHistorial() throws Exception {
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.migraciones[0].app").value("VEGAPUNK"))
                .andExpect(jsonPath("$.migraciones[0].aplicadas").value(3))
                .andExpect(jsonPath("$.migraciones[0].fallos").value(1))
                // El historial de prueba marca aplicadas 3 versiones; quedan
                // pendientes el resto de ficheros del classpath (incluida la
                // migracion de permisos/notificaciones de la fase de seguridad).
                .andExpect(jsonPath("$.migraciones[0].pendientes").value(2))
                .andExpect(jsonPath("$.migraciones[0].estado").value("CON_FALLOS"));
    }

    @Test
    void lasMigracionesAjenasSeMarcanComoNoDisponiblesSinEsquema() throws Exception {
        // Sin el rol egghead_monitor (fase 5) no se puede leer el historial de
        // Franky ni de Robin: se declara en vez de dar datos falsos.
        mvc.perform(get("/api/v1/admin/status").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.migraciones[1].app").value("FRANKY"))
                .andExpect(jsonPath("$.migraciones[1].aplicadas").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.migraciones[1].estado", org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is("SIN_PERMISO"),
                        org.hamcrest.Matchers.is("NO_DISPONIBLE"),
                        org.hamcrest.Matchers.is("ERROR"))))
                .andExpect(jsonPath("$.migraciones[2].app").value("ROBIN"))
                .andExpect(jsonPath("$.migraciones[2].aplicadas").value(org.hamcrest.Matchers.nullValue()));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String bearer(String username) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", PASSWORD,
                                "app", "plat".equals(username) ? "EGGHEAD" : "FRANKY"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(
                    digest.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
