package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Listado paginado de /api/v1/admin/usuarios: paginacion, filtros y alcance.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-admin-usuarios;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class UsuarioAdminControllerTest {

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
        guardar("robinuser", "robinuser@robin.test", Rol.ROBIN_EMPRESA, App.ROBIN);
    }

    // ------------------------------------------------------------------
    // Contrato y paginacion
    // ------------------------------------------------------------------

    @Test
    void sinSesionResponde401() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void unRolNoAdministrativoRecibe403() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios").header("Authorization", bearer("operario")))
                .andExpect(status().isForbidden());
    }

    @Test
    void paginaPorDefectoDevuelveLosPrimeros() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios").header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void paginaYLoteSeRespetan() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?page=1&size=2")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void unaPaginaFueraDeRangoDevuelveVaciaSinError() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?page=99&size=2")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(5));
    }

    @Test
    void unLoteExcesivoSeLimita() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?size=5000")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(200));
    }

    // ------------------------------------------------------------------
    // Filtros
    // ------------------------------------------------------------------

    @Test
    void filtraPorAplicacion() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?app=ROBIN")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].app").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("ROBIN"))));
    }

    @Test
    void filtraPorRol() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?rol=CAMIONERO")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].username").value("operario"));
    }

    @Test
    void filtraPorEstadoActivo() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/{id}/activo/{activo}", idDe("robinuser"), false)
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/usuarios?activo=false")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].username").value("robinuser"));
    }

    @Test
    void buscaPorNombreOEmail() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?q=operario")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].username").value("operario"));
    }

    @Test
    void unaAplicacionDesconocidaResponde400() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?app=INVENTADA")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unRolDesconocidoResponde400() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?rol=NO_EXISTE")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------
    // Alcance
    // ------------------------------------------------------------------

    @Test
    void elAdministradorDeFrankyNoAmpliaSuAlcancePidienOtraAplicacion() throws Exception {
        // Pide ROBIN pero solo puede gestionar FRANKY: se le sirve lo suyo.
        mvc.perform(get("/api/v1/admin/usuarios?app=ROBIN")
                        .header("Authorization", bearer("adminf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].app").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("FRANKY"))));
    }

    @Test
    void elAdministradorDeRobinSoloAlcanzaSuAplicacion() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios")
                        .header("Authorization", bearer("adminr")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].app").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("ROBIN"))));
    }

    @Test
    void laPlataformaAlcanzaTodasLasAplicaciones() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios?app=EGGHEAD")
                        .header("Authorization", bearer("plat")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].username").value("plat"));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void guardar(String username, String email, Rol rol, App app) {
        usuarios.guardar(Usuario.crearNuevo(username, email, hash(PASSWORD),
                username, "", rol, app));
    }

    private Long idDe(String username) {
        return usuarios.listarTodos().stream()
                .filter(u -> u.getUsername().equals(username))
                .map(Usuario::getId)
                .findFirst()
                .orElseThrow();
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
