package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.seguridad.CredencialInvalidaException;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.CredencialTecnicaJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Credenciales tecnicas de aplicacion: creacion, validacion, revocacion,
 * caducidad, ambitos, aislamiento por app y no exposicion del secreto.
 * El secreto solo existe en el DTO de creacion/rotacion; en BD solo su hash.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-credenciales;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class CredencialesTecnicasTest {

    @Autowired private UsuarioRepository usuarios;
    @Autowired private CredencialTecnicaJpaRepository repo;
    @Autowired private CredencialesTecnicasService credenciales;
    @Autowired private MockMvc mockMvc;

    private Sesion plataforma() {
        Usuario u = usuarios.buscarPorUsernameYApp("platcred", App.EGGHEAD)
                .orElseGet(() -> usuarios.guardar(Usuario.crearNuevo("platcred",
                        "platcred@egghead.local", PasswordHasher.hash("clave-secreta-1"),
                        "Plat", "Cred", Rol.EGGHEAD_ADMIN, App.EGGHEAD)));
        return new Sesion(u.getId(), u.getUsername(), u.getRol(), u.getApp(), null);
    }

    private CredencialesTecnicasService.CredencialCreadaDto crear(App app) {
        return credenciales.crear(plataforma(), app,
                List.of("CORREO_ENVIAR", "CORREO_CONSULTAR"), null);
    }

    @Test
    void crearYValidarCorrectamenteYSinGuardarElSecreto() {
        var creada = crear(App.FRANKY);

        var validada = credenciales.validar(creada.credencial().identificador(), creada.secreto());
        assertThat(validada.app()).isEqualTo(App.FRANKY);
        assertThat(validada.ambitos()).containsExactlyInAnyOrder("CORREO_ENVIAR", "CORREO_CONSULTAR");

        // En BD solo hay hash: nunca el secreto original.
        var dbo = repo.findByIdentificador(creada.credencial().identificador()).orElseThrow();
        assertThat(dbo.getSecretoHash()).isNotEqualTo(creada.secreto());
        assertThat(dbo.getSecretoHash()).doesNotContain(creada.secreto());
        assertThat(dbo.getSecretoHash()).isEqualTo(PasswordHasher.hash(creada.secreto()));

        // El DTO de consulta no expone secreto ni hash.
        var lista = credenciales.listar(plataforma(), App.FRANKY);
        assertThat(lista).hasSizeGreaterThanOrEqualTo(1);
        assertThat(lista.get(0).toString())
                .doesNotContain(creada.secreto())
                .doesNotContain(dbo.getSecretoHash());
    }

    @Test
    void secretoIncorrectoRechazado() {
        var creada = crear(App.ROBIN);
        assertThatThrownBy(() -> credenciales.validar(
                creada.credencial().identificador(), "secreto-incorrecto-12345"))
                .isInstanceOf(CredencialInvalidaException.class);
        assertThatThrownBy(() -> credenciales.validar("robin-noexiste", creada.secreto()))
                .isInstanceOf(CredencialInvalidaException.class);
    }

    @Test
    void revocadaYCaducadaRechazadas() {
        var creada = crear(App.FRANKY);
        credenciales.revocar(plataforma(), creada.credencial().id());
        assertThatThrownBy(() -> credenciales.validar(
                creada.credencial().identificador(), creada.secreto()))
                .isInstanceOf(CredencialInvalidaException.class);

        var caducada = credenciales.crear(plataforma(), App.FRANKY,
                List.of("CORREO_ENVIAR"), LocalDateTime.now().plusDays(1));
        var dbo = repo.findById(caducada.credencial().id()).orElseThrow();
        dbo.setExpiraEn(LocalDateTime.now().minusMinutes(1));
        repo.save(dbo);
        assertThatThrownBy(() -> credenciales.validar(
                caducada.credencial().identificador(), caducada.secreto()))
                .isInstanceOf(CredencialInvalidaException.class);
    }

    @Test
    void ambitoInsuficienteEsDenegadoYElSuficientePasa() {
        var creada = credenciales.crear(plataforma(), App.FRANKY,
                List.of("CORREO_CONSULTAR"), null);
        assertThatThrownBy(() -> credenciales.validarConAmbito(
                creada.credencial().identificador(), creada.secreto(), "CORREO_ENVIAR"))
                .isInstanceOf(AutorizacionDenegadaException.class);
        assertThat(credenciales.validarConAmbito(
                creada.credencial().identificador(), creada.secreto(), "CORREO_CONSULTAR")
                .app()).isEqualTo(App.FRANKY);
    }

    @Test
    void unaCredencialFrankyNoSeIdentificaComoRobin() {
        var creadaFranky = crear(App.FRANKY);
        var validada = credenciales.validar(
                creadaFranky.credencial().identificador(), creadaFranky.secreto());
        // La app la dicta la credencial en BD, no el cliente.
        assertThat(validada.app()).isEqualTo(App.FRANKY);
        assertThat(validada.app()).isNotEqualTo(App.ROBIN);
    }

    @Test
    void rotarInvalidaElSecretoAnteriorYElNuevoValida() {
        var creada = crear(App.ROBIN);
        var rotada = credenciales.rotar(plataforma(), creada.credencial().id());
        assertThat(rotada.secreto()).isNotEqualTo(creada.secreto());
        assertThat(rotada.credencial().identificador())
                .isEqualTo(creada.credencial().identificador());

        assertThatThrownBy(() -> credenciales.validar(
                creada.credencial().identificador(), creada.secreto()))
                .isInstanceOf(CredencialInvalidaException.class);
        assertThat(credenciales.validar(
                rotada.credencial().identificador(), rotada.secreto()).app())
                .isEqualTo(App.ROBIN);
    }

    @Test
    void soloLaPlataformaGestionaCredenciales() {
        Usuario adminFranky = usuarios.buscarPorUsernameYApp("admcred", App.FRANKY)
                .orElseGet(() -> usuarios.guardar(Usuario.crearNuevo("admcred",
                        "admcred@franky.local", PasswordHasher.hash("clave-secreta-1"),
                        "Adm", "Cred", Rol.ADMIN_GENERAL, App.FRANKY)));
        Sesion sesionFranky = new Sesion(adminFranky.getId(), adminFranky.getUsername(),
                adminFranky.getRol(), adminFranky.getApp(), null);

        assertThatThrownBy(() -> credenciales.crear(sesionFranky, App.FRANKY,
                List.of("CORREO_ENVIAR"), null))
                .isInstanceOf(AutorizacionDenegadaException.class);
        assertThatThrownBy(() -> credenciales.listar(sesionFranky, App.FRANKY))
                .isInstanceOf(AutorizacionDenegadaException.class);
    }

    @Test
    void porHttpLaCredencialTecnicaNoAbreEndpointsDeUsuario() throws Exception {
        var creada = crear(App.FRANKY);
        String clave = creada.credencial().identificador() + "." + creada.secreto();

        // Con X-Api-Key valida la peticion pasa el filtro tecnico, pero sigue
        // sin sesion de usuario: el interceptor responde 401 (no 200).
        mockMvc.perform(get("/api/v1/usuarios").header("X-Api-Key", clave))
                .andExpect(status().isUnauthorized());

        // Y una clave invalida ni siquiera llega al controlador.
        mockMvc.perform(get("/api/v1/usuarios").header("X-Api-Key", "franky-x.secreto-malo"))
                .andExpect(status().isUnauthorized());
    }
}
