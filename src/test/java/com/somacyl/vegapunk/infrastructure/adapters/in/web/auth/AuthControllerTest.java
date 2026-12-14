package com.somacyl.vegapunk.infrastructure.adapters.in.web.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenDbo;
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
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-auth;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private AuthTokenJpaRepository tokens;

    @BeforeEach
    void setUp() {
        tokens.deleteAll();
        usuarios.listarTodos().forEach(u -> usuarios.eliminar(u.getId()));

        usuarios.guardar(Usuario.crearNuevo(
                "ana", "ana@franky.test", hash("secreta"), "Ana", "Garcia", Rol.CAMIONERO, App.FRANKY));
        usuarios.guardar(Usuario.crearNuevo(
                "ana", "ana@robin.test", hash("secreta"), "Ana", "Garcia", Rol.ROBIN_EMPRESA, App.ROBIN));
        usuarios.guardar(Usuario.crearNuevo(
                "solo-franky", "solo-franky@franky.test", hash("secreta"), "Solo", "Franky", Rol.EMPRESA, App.FRANKY));
        usuarios.guardar(Usuario.crearNuevo(
                "solo-robin", "solo-robin@robin.test", hash("secreta"), "Solo", "Robin", Rol.ROBIN_EMPRESA, App.ROBIN));
        usuarios.guardar(Usuario.crearNuevo(
                "plat", "plat@egghead.test", hash("secreta"), "Plata", "", Rol.EGGHEAD_ADMIN, App.EGGHEAD));
        // Cuenta de EGGHEAD con un rol que no es de plataforma: no debe poder
        // entrar en la consola aunque exista en la base de datos.
        usuarios.guardar(Usuario.crearNuevo(
                "invitado", "invitado@egghead.test", hash("secreta"), "Invitado", "", Rol.EMPRESA, App.EGGHEAD));
    }

    @Test
    void loginEnFrankyDevuelveTokenYMe() throws Exception {
        String token = login("ana", "secreta", "FRANKY");

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.app").value("FRANKY"))
                .andExpect(jsonPath("$.rol").value("CAMIONERO"));
    }

    @Test
    void loginEnRobinDevuelveElRolDeRobin() throws Exception {
        String token = login("ana", "secreta", "ROBIN");

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app").value("ROBIN"))
                .andExpect(jsonPath("$.rol").value("ROBIN_EMPRESA"));
    }

    @Test
    void unUsuarioDeFrankyNoPuedeEntrarEnRobin() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("solo-franky", "secreta", "ROBIN")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinAppSeUsaFrankyPorDefecto() throws Exception {
        String token = login("solo-franky", "secreta", null);

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app").value("FRANKY"));
    }

    @Test
    void logoutRevocaElToken() throws Exception {
        String token = login("ana", "secreta", "FRANKY");

        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenExpiradoSeRechaza() throws Exception {
        String token = login("ana", "secreta", "FRANKY");

        AuthTokenDbo dbo = tokens.findByTokenAndRevocadoFalse(token).orElseThrow();
        dbo.setExpiraEn(LocalDateTime.now().minusMinutes(1));
        tokens.save(dbo);

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenDesconocidoSeRechaza() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer token-inventado"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenDeOtraAppSeRechaza() throws Exception {
        String token = login("ana", "secreta", "FRANKY");

        AuthTokenDbo dbo = tokens.findByTokenAndRevocadoFalse(token).orElseThrow();
        dbo.setApp(App.ROBIN);
        tokens.save(dbo);

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lasRespuestasDeAutenticacionNoSeCachean() throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("ana", "secreta", "FRANKY")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn();

        String token = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    // ------------------------------------------------------------------
    // Egghead (plataforma) y regresion de Robin
    // ------------------------------------------------------------------

    @Test
    void loginEnEggheadDevuelveElRolDePlataforma() throws Exception {
        String token = login("plat", "secreta", "EGGHEAD");

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("plat"))
                .andExpect(jsonPath("$.app").value("EGGHEAD"))
                .andExpect(jsonPath("$.rol").value("EGGHEAD_ADMIN"));
    }

    @Test
    void unaCuentaDeEggheadSinRolDePlataformaNoPuedeEntrar() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("invitado", "secreta", "EGGHEAD")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unaAplicacionDesconocidaNoSeInterpretaComoFranky() throws Exception {
        // Antes: "PEPE" se convertia silenciosamente en FRANKY y podia entrar
        // un usuario de Franky con una app inventada.
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("solo-franky", "secreta", "PEPE")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elUsuarioDeRobinNoPuedeIniciarEnFranky() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("solo-robin", "secreta", "FRANKY")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elTokenDeRobinSePuedeCerrarSesion() throws Exception {
        String token = login("solo-robin", "secreta", "ROBIN");

        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meSinCabeceraDeAutorizacionResponde401() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void unUsuarioDesactivadoNoPuedeIniciarSesion() throws Exception {
        Usuario robin = usuarios.buscarPorUsernameYApp("solo-robin", App.ROBIN).orElseThrow();
        robin.desactivar();
        usuarios.guardar(robin);

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("solo-robin", "secreta", "ROBIN")))
                .andExpect(status().isUnauthorized());
    }

    private String login(String username, String password, String app) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username, password, app)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String loginBody(String username, String password, String app) throws Exception {
        Map<String, String> body = app == null
                ? Map.of("username", username, "password", password)
                : Map.of("username", username, "password", password, "app", app);
        return objectMapper.writeValueAsString(body);
    }

    private String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
