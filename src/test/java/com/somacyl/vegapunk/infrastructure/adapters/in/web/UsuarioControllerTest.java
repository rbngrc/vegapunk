package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Politica de autorizacion de /api/v1/usuarios.
 *
 * Se comprueba que el rol <strong>y</strong> la app se evaluan juntos: el
 * administrador de una aplicacion no alcanza usuarios de la otra, y solo la
 * sesion de plataforma gestiona el ecosistema completo.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-usuarios;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class UsuarioControllerTest {

    private static final String PASSWORD = "clave-secreta-1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private AuthTokenJpaRepository tokens;

    private Long idPlataforma;
    private Long idAdminFranky;
    private Long idAdminRobin;
    private Long idOperario;
    private Long idUsuarioRobin;

    @BeforeEach
    void setUp() {
        tokens.deleteAll();
        usuarios.listarTodos().forEach(u -> usuarios.eliminar(u.getId()));

        idPlataforma = guardar("plat", "plat@egghead.test", Rol.EGGHEAD_ADMIN, App.EGGHEAD);
        idAdminFranky = guardar("adminf", "adminf@franky.test", Rol.ADMIN_GENERAL, App.FRANKY);
        idAdminRobin = guardar("adminr", "adminr@robin.test", Rol.ROBIN_MASTER, App.ROBIN);
        idOperario = guardar("operario", "operario@franky.test", Rol.CAMIONERO, App.FRANKY);
        idUsuarioRobin = guardar("robinuser", "robinuser@robin.test", Rol.ROBIN_EMPRESA, App.ROBIN);
    }

    // ------------------------------------------------------------------
    // Autenticacion
    // ------------------------------------------------------------------

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenDesconocidoResponde401() throws Exception {
        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer inventado"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conSesionDevuelveUnaListaJsonCompatible() throws Exception {
        // Contrato historico: sigue siendo un array, no un envoltorio paginado.
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(5));
    }

    // ------------------------------------------------------------------
    // Alcance de lectura
    // ------------------------------------------------------------------

    @Test
    void laPlataformaVeUsuariosDeTodasLasAplicaciones() throws Exception {
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void elAdministradorDeFrankySoloVeUsuariosDeFranky() throws Exception {
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("adminf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].app", org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("FRANKY"))));
    }

    @Test
    void elAdministradorDeRobinSoloVeUsuariosDeRobin() throws Exception {
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("adminr")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].app", org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("ROBIN"))));
    }

    @Test
    void unUsuarioSinRolAdministrativoRecibe403() throws Exception {
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("operario")))
                .andExpect(status().isForbidden());
    }

    @Test
    void laPlataformaPuedeConsultarUnUsuarioDeCualquierApp() throws Exception {
        mvc.perform(get("/api/v1/usuarios/{id}", idUsuarioRobin)
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("robinuser"));
    }

    @Test
    void elAdministradorDeFrankyNoPuedeConsultarUnUsuarioDeRobin() throws Exception {
        mvc.perform(get("/api/v1/usuarios/{id}", idUsuarioRobin)
                        .header("Authorization", bearer("adminf")))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // Alcance de escritura
    // ------------------------------------------------------------------

    @Test
    void elAdministradorDeFrankyNoPuedeCrearUsuariosDeRobin() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", bearer("adminf"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("nuevo", "nuevo@robin.test", "ROBIN_EMPRESA", "ROBIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorDeFrankyNoPuedeActualizarUsuariosDeRobin() throws Exception {
        mvc.perform(put("/api/v1/usuarios/{id}", idUsuarioRobin)
                        .header("Authorization", bearer("adminf"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("robinuser", "otro@robin.test", "ROBIN_EMPRESA", "ROBIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorDeFrankyNoPuedeDesactivarUsuariosDeRobin() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/{id}/activo/{activo}", idUsuarioRobin, false)
                        .header("Authorization", bearer("adminf")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorDeFrankyNoPuedeEliminarUsuariosDeRobin() throws Exception {
        mvc.perform(delete("/api/v1/usuarios/{id}", idUsuarioRobin)
                        .header("Authorization", bearer("adminf")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorDeRobinSiPuedeGestionarUsuariosDeRobin() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/{id}/activo/{activo}", idUsuarioRobin, false)
                        .header("Authorization", bearer("adminr")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void elAdministradorDeRobinNoPuedeGestionarUsuariosDeFranky() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/{id}/activo/{activo}", idAdminFranky, false)
                        .header("Authorization", bearer("adminr")))
                .andExpect(status().isForbidden());
    }

    @Test
    void laPlataformaPuedeCrearUsuariosEnCualquierAplicacion() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("nuevo", "nuevo@robin.test", "ROBIN_EMPRESA", "ROBIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app").value("ROBIN"))
                .andExpect(jsonPath("$.rol").value("ROBIN_EMPRESA"));
    }

    // ------------------------------------------------------------------
    // Validacion y proteccion frente a bloqueos
    // ------------------------------------------------------------------

    @Test
    void crearSinPasswordValidoResponde400() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("corto", "corto@franky.test", "EMPRESA", "FRANKY", "corto")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearConRolDeOtraAplicacionResponde400() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("mal", "mal@robin.test", "ADMIN_GENERAL", "ROBIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearConAplicacionDesconocidaResponde400() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("mal", "mal@franky.test", "EMPRESA", "INVENTADA")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void noPuedesEliminarTuPropiaCuenta() throws Exception {
        mvc.perform(delete("/api/v1/usuarios/{id}", idPlataforma)
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void noPuedesDesactivarTuPropiaCuenta() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/{id}/activo/{activo}", idPlataforma, false)
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unUsuarioCreadoSePuedeConsultarConSuSesion() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", bearer("adminf"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("alta", "alta@franky.test", "EMPRESA", "FRANKY")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("adminf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    // ------------------------------------------------------------------
    // Contrasenas y sesiones
    // ------------------------------------------------------------------

    @Test
    void cambiarPasswordRevocaLasSesionesAbiertas() throws Exception {
        String tokenPrevio = bearer("robinuser");

        mvc.perform(get("/api/v1/usuarios/{id}/sesiones", idUsuarioRobin)
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesionesActivas").value(1));

        mvc.perform(post("/api/v1/usuarios/{id}/password", idUsuarioRobin)
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("password", "clave-nueva-7"))))
                .andExpect(status().isNoContent());

        // El token emitido con la clave anterior deja de servir.
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tokenPrevio))
                .andExpect(status().isUnauthorized());

        // Y la nueva clave permite entrar.
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "robinuser", "password", "clave-nueva-7",
                                "app", "ROBIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void lasSesionesNoExponenElValorDeLosTokens() throws Exception {
        bearer("robinuser");

        mvc.perform(get("/api/v1/usuarios/{id}/sesiones", idUsuarioRobin)
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokens").doesNotExist())
                .andExpect(jsonPath("$.ultimoAcceso").exists())
                .andExpect(jsonPath("$.sesionesActivas").value(1));
    }

    @Test
    void unaPasswordCortaResponde400() throws Exception {
        mvc.perform(post("/api/v1/usuarios/{id}/password", idUsuarioRobin)
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("password", "corta"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unAdministradorDeAppNoPuedeCambiarPasswordDeOtraApp() throws Exception {
        mvc.perform(post("/api/v1/usuarios/{id}/password", idUsuarioRobin)
                        .header("Authorization", bearer("adminf"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("password", "clave-nueva-7"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void laPlataformaPuedeCambiarPasswordEnCualquierAplicacion() throws Exception {
        mvc.perform(post("/api/v1/usuarios/{id}/password", idUsuarioRobin)
                        .header("Authorization", bearer("plat"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("password", "clave-nueva-7"))))
                .andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Long guardar(String username, String email, Rol rol, App app) {
        Usuario usuario = Usuario.crearNuevo(username, email, hash(PASSWORD),
                username, "", rol, app);
        return repositoryId(usuario);
    }

    private Long repositoryId(Usuario usuario) {
        return usuarios.guardar(usuario).getId();
    }

    private String body(String username, String email, String rol, String app) throws Exception {
        return body(username, email, rol, app, PASSWORD);
    }

    private String body(String username, String email, String rol, String app, String password)
            throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "username", username,
                "email", email,
                "rol", rol,
                "app", app,
                "password", password));
    }

    private String bearer(String username) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", PASSWORD,
                                "app", appDe(username)))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String appDe(String username) {
        return switch (username) {
            case "plat" -> "EGGHEAD";
            case "adminr", "robinuser" -> "ROBIN";
            default -> "FRANKY";
        };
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
