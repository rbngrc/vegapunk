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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Catalogo de roles: se expone el enum existente sin inventar roles, y el
 * alcance lo decide la sesion.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-roles;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class RolControllerTest {

    private static final String PASSWORD = "clave-secreta-1";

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
        guardar("plat", "plat@egghead.test", Rol.EGGHEAD_ADMIN, App.EGGHEAD);
        guardar("adminf", "adminf@franky.test", Rol.ADMIN_GENERAL, App.FRANKY);
        guardar("adminr", "adminr@robin.test", Rol.ROBIN_MASTER, App.ROBIN);
        guardar("operario", "operario@franky.test", Rol.CAMIONERO, App.FRANKY);
    }

    // ------------------------------------------------------------------
    // Autorizacion
    // ------------------------------------------------------------------

    @Test
    void sinSesionResponde401() throws Exception {
        mvc.perform(get("/api/v1/roles")).andExpect(status().isUnauthorized());
    }

    @Test
    void unRolNoAdministrativoRecibe403() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer("operario")))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // Catalogo
    // ------------------------------------------------------------------

    @Test
    void laPlataformaVeTodoElCatalogoSinRolesNuevos() throws Exception {
        // 1 de plataforma + 6 de Franky + 4 de Robin = 11, los mismos que el enum.
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(11));
    }

    @Test
    void seDistingueElRolDePlataforma() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.rol == 'EGGHEAD_ADMIN')].app",
                        org.hamcrest.Matchers.hasItem("EGGHEAD")))
                .andExpect(jsonPath("$[?(@.rol == 'EGGHEAD_ADMIN')].esPlataforma",
                        org.hamcrest.Matchers.hasItem(true)))
                .andExpect(jsonPath("$[?(@.rol == 'EGGHEAD_ADMIN')].administra",
                        org.hamcrest.Matchers.hasItem(true)));
    }

    @Test
    void seDistingueUnRolDeAplicacion() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.rol == 'CAMIONERO')].app",
                        org.hamcrest.Matchers.hasItem("FRANKY")))
                .andExpect(jsonPath("$[?(@.rol == 'CAMIONERO')].esPlataforma",
                        org.hamcrest.Matchers.hasItem(false)))
                .andExpect(jsonPath("$[?(@.rol == 'CAMIONERO')].usuarios",
                        org.hamcrest.Matchers.hasItem(1)));
    }

    @Test
    void elAdministradorDeFrankySoloVeLosRolesDeFranky() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer("adminf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[*].app").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("FRANKY"))));
    }

    @Test
    void elAdministradorDeRobinSoloVeLosRolesDeRobin() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer("adminr")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[*].app").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("ROBIN"))));
    }

    // ------------------------------------------------------------------
    // Usuarios por rol
    // ------------------------------------------------------------------

    @Test
    void listaLosUsuariosDeUnRol() throws Exception {
        mvc.perform(get("/api/v1/roles/CAMIONERO/usuarios").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("operario"));
    }

    @Test
    void laPlataformaVeLosUsuariosDelRolDePlataforma() throws Exception {
        mvc.perform(get("/api/v1/roles/EGGHEAD_ADMIN/usuarios")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("plat"));
    }

    @Test
    void unRolDesconocidoResponde400() throws Exception {
        mvc.perform(get("/api/v1/roles/NO_EXISTE/usuarios")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unAdministradorNoAlcanzaUsuariosDeRolesAjenos() throws Exception {
        // El rol existe, pero Robin no pertenece al alcance de Franky.
        mvc.perform(get("/api/v1/roles/ROBIN_MASTER/usuarios")
                        .header("Authorization", bearer("adminf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void guardar(String username, String email, Rol rol, App app) {
        usuarios.guardar(Usuario.crearNuevo(username, email, hash(PASSWORD),
                username, "", rol, app));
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
            case "adminr" -> "ROBIN";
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
