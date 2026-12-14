package com.somacyl.vegapunk.application.auth;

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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Procedimiento de bootstrap: alta del primer administrador sin ninguna
 * credencial predeterminada y con cierre automatico tras el primer uso.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-bootstrap;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class BootstrapAdminServiceTest {

    private static final String PASSWORD = "clave-de-prueba-9";

    @Autowired
    private BootstrapAdminService servicio;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private AuthTokenJpaRepository tokens;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        tokens.deleteAll();
        usuarios.listarTodos().forEach(u -> usuarios.eliminar(u.getId()));
    }

    // ------------------------------------------------------------------
    // Camino feliz
    // ------------------------------------------------------------------

    @Test
    void creaElPrimerAdministradorDeLaPlataforma() {
        Usuario creado = servicio.crearAdministrador(
                App.EGGHEAD, "plat", null, PASSWORD);

        assertThat(creado.getRol()).isEqualTo(Rol.EGGHEAD_ADMIN);
        assertThat(creado.getApp()).isEqualTo(App.EGGHEAD);
        assertThat(creado.isActivo()).isTrue();
        assertThat(creado.getEmail()).isEqualTo("plat@egghead.local");
    }

    @Test
    void laContrasenaNoSeGuardaEnClaro() {
        servicio.crearAdministrador(App.EGGHEAD, "plat", null, PASSWORD);

        Usuario guardado = usuarios.buscarPorUsername("plat").orElseThrow();
        assertThat(guardado.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(guardado.getPasswordHash()).doesNotContain(PASSWORD);
    }

    @Test
    void laCuentaCreadaPuedeIniciarSesion() throws Exception {
        servicio.crearAdministrador(App.EGGHEAD, "plat", null, PASSWORD);

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "plat", "password", PASSWORD, "app", "EGGHEAD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EGGHEAD_ADMIN"))
                .andExpect(jsonPath("$.app").value("EGGHEAD"));
    }

    /** Regresion: con el bootstrap se recupera el acceso a Robin. */
    @Test
    void creaElPrimerAdministradorDeRobinYPermiteEntrar() throws Exception {
        Usuario robin = servicio.crearAdministrador(App.ROBIN, "robinmaster", null, PASSWORD);

        assertThat(robin.getRol()).isEqualTo(Rol.ROBIN_MASTER);
        assertThat(robin.getApp()).isEqualTo(App.ROBIN);

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "robinmaster", "password", PASSWORD, "app", "ROBIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ROBIN_MASTER"))
                .andExpect(jsonPath("$.app").value("ROBIN"));
    }

    // ------------------------------------------------------------------
    // Cierre tras el primer uso
    // ------------------------------------------------------------------

    @Test
    void elBootstrapQuedaCerradoTrasElPrimerUso() {
        servicio.crearAdministrador(App.EGGHEAD, "plat", null, PASSWORD);

        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "otro", null, PASSWORD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cerrado");
    }

    @Test
    void cerrarElBootstrapDeUnaAppNoCierraElDeOtra() {
        servicio.crearAdministrador(App.EGGHEAD, "plat", null, PASSWORD);

        assertThat(servicio.yaExisteAdministradorDe(App.EGGHEAD)).isTrue();
        assertThat(servicio.yaExisteAdministradorDe(App.ROBIN)).isFalse();

        assertThat(servicio.crearAdministrador(App.ROBIN, "robinmaster", null, PASSWORD))
                .isNotNull();
    }

    // ------------------------------------------------------------------
    // Politica de credenciales
    // ------------------------------------------------------------------

    @Test
    void rechazaContrasenaCorta() {
        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "plat", null, "corta1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("caracteres");
    }

    @Test
    void rechazaContrasenaVacia() {
        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "plat", null, "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaContrasenaPredecible() {
        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "plat", null, "password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("predecible");
    }

    @Test
    void rechazaContrasenaIgualAlUsuario() {
        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "administrador", null,
                        "administrador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nombre de usuario");
    }

    @Test
    void rechazaUsuarioEnBlanco() {
        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "  ", null, PASSWORD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("obligatorio");
    }

    @Test
    void rechazaUsuarioRepetidoEnLaMismaAplicacion() {
        // Un usuario que no es administrador: el bootstrap sigue abierto y
        // debe fallar por duplicidad, no por cierre.
        usuarios.guardar(Usuario.crearNuevo("invitado", "invitado@egghead.test",
                hash(PASSWORD), "Invitado", "", Rol.EMPRESA, App.EGGHEAD));

        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "invitado", null, PASSWORD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ya existe");
    }

    @Test
    void rechazaEmailRepetidoEnLaMismaAplicacion() {
        // Se deriva `usuario@egghead.local`, asi que se duplica ese email.
        usuarios.guardar(Usuario.crearNuevo("otro", "plat@egghead.local",
                hash(PASSWORD), "Otro", "", Rol.EMPRESA, App.EGGHEAD));

        assertThatThrownBy(() -> servicio.crearAdministrador(App.EGGHEAD, "plat", null, PASSWORD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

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
