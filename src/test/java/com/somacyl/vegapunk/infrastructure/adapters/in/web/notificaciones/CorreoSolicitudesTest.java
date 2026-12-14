package com.somacyl.vegapunk.infrastructure.adapters.in.web.notificaciones;

import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.notificaciones.CorreoSender;
import com.somacyl.vegapunk.application.notificaciones.EnvioNotificacionesService;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.CorreoSolicitudJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fase 2: solicitudes de correo multiaplicacion. Doble de CorreoSender:
 * nunca se envia correo real. La BBDD H2 se comparte entre tests de la clase.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-correo-solicitudes;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class CorreoSolicitudesTest {

    @MockBean
    private CorreoSender correo;

    @Autowired private UsuarioRepository usuarios;
    @Autowired private CredencialesTecnicasService credenciales;
    @Autowired private CorreoSolicitudJpaRepository solicitudesRepo;
    @Autowired private EnvioJpaRepository enviosRepo;
    @Autowired private EnvioNotificacionesService envioService;
    @Autowired private MockMvc mockMvc;

    @BeforeEach
    void smtpActivo() {
        Mockito.reset(correo);
        when(correo.configurado()).thenReturn(true);
        when(correo.info()).thenReturn(new CorreoSender.Info(true, "mail.test", 587,
                "noreply@test.local", true, false));
    }

    private Sesion plataforma() {
        Usuario u = usuarios.buscarPorUsernameYApp("platmail", App.EGGHEAD)
                .orElseGet(() -> usuarios.guardar(Usuario.crearNuevo("platmail",
                        "platmail@egghead.local", PasswordHasher.hash("clave-secreta-1"),
                        "Plat", "Mail", Rol.EGGHEAD_ADMIN, App.EGGHEAD)));
        return new Sesion(u.getId(), u.getUsername(), u.getRol(), u.getApp(), null);
    }

    private String claveDe(App app, String... ambitos) {
        var creada = credenciales.crear(plataforma(), app, List.of(ambitos), null);
        return creada.credencial().identificador() + "." + creada.secreto();
    }

    private MvcResult solicitar(String clave, String idempotencia, String cuerpo) throws Exception {
        return mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", clave)
                        .header("Idempotency-Key", idempotencia)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andReturn();
    }


    private static long idDe(MvcResult resultado) throws Exception {
        Number id = com.jayway.jsonpath.JsonPath.read(
                resultado.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private static String cuerpo(String... destinatarios) {
        StringBuilder sb = new StringBuilder("{\"plantillaCodigo\":\"sistema.prueba\",\"destinatarios\":[");
        for (int i = 0; i < destinatarios.length; i++) {
            if (i > 0) sb.append(',');
            sb.append('"').append(destinatarios[i]).append('"');
        }
        return sb.append("],\"variables\":{\"mensaje\":\"Hola\"}}").toString();
    }

    @Test
    void frankyYRobinPuedenSolicitarConCredencialValida() throws Exception {
        String franky = claveDe(App.FRANKY, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        var resultadoFranky = solicitar(franky, "franky-ok-1", cuerpo("uno@test.local"));
        assertThat(resultadoFranky.getResponse().getStatus()).isEqualTo(201);
        long idFranky = idDe(resultadoFranky);
        assertThat(idFranky).isPositive();

        var solicitud = solicitudesRepo.findById(idFranky).orElseThrow();
        assertThat(solicitud.getOrigenApp()).isEqualTo("FRANKY");
        assertThat(solicitud.getPlantillaCodigo()).isEqualTo("sistema.prueba");
        var envios = enviosRepo.findByEventoId(solicitud.getEventoId());
        assertThat(envios).hasSize(1);
        assertThat(envios.get(0).getDestinatarioEmail()).isEqualTo("uno@test.local");
        assertThat(envios.get(0).getDestinatarioId()).isNull();
        assertThat(envios.get(0).getEstado()).isEqualTo("PENDIENTE");

        String robin = claveDe(App.ROBIN, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        var resultadoRobin = solicitar(robin, "robin-ok-1", cuerpo("dos@test.local"));
        assertThat(resultadoRobin.getResponse().getStatus()).isEqualTo(201);
    }

    @Test
    void sinAmbitoDeEnvio403EInvalida401() throws Exception {
        String soloConsulta = claveDe(App.FRANKY, "CORREO_CONSULTAR");
        solicitar(soloConsulta, "sin-ambito-1", cuerpo("x@test.local"))
                .getResponse();
        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", soloConsulta)
                        .header("Idempotency-Key", "sin-ambito-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("x@test.local")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", "franky-x.secreto-malo")
                        .header("Idempotency-Key", "invalida-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("x@test.local")))
                .andExpect(status().isUnauthorized());

        var revocable = credenciales.crear(plataforma(), App.FRANKY,
                List.of("CORREO_ENVIAR"), null);
        credenciales.revocar(plataforma(), revocable.credencial().id());
        String revocada = revocable.credencial().identificador() + "." + revocable.secreto();
        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", revocada)
                        .header("Idempotency-Key", "revocada-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("x@test.local")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noSePuedeFalsificarLaAplicacionNiElRemitente() throws Exception {
        String franky = claveDe(App.FRANKY, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        String cuerpoTramposo = "{\"app\":\"ROBIN\",\"from\":\"robin@test.local\","
                + "\"plantillaCodigo\":\"sistema.prueba\",\"destinatarios\":[\"dest@test.local\"],"
                + "\"variables\":{\"mensaje\":\"Hola\"}}";
        var resultado = solicitar(franky, "falsificar-1", cuerpoTramposo);
        assertThat(resultado.getResponse().getStatus()).isEqualTo(201);

        long id = idDe(resultado);
        assertThat(solicitudesRepo.findById(id).orElseThrow().getOrigenApp())
                .isEqualTo("FRANKY");

        // Al despachar, el correo sale con la plantilla de Vegapunk (sin From del cliente).
        var envio = enviosRepo.findByEventoId(
                solicitudesRepo.findById(id).orElseThrow().getEventoId()).get(0);
        envioService.intentar(envio);
        ArgumentCaptor<String> asunto = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> cuerpoCorreo = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(anyString(), asunto.capture(), cuerpoCorreo.capture());
        assertThat(asunto.getValue()).contains("[Egghead]");
        assertThat(cuerpoCorreo.getValue()).contains("Hola");
    }

    @Test
    void unaAplicacionNoConsultaSolicitudesDeOtra() throws Exception {
        String franky = claveDe(App.FRANKY, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        String robin = claveDe(App.ROBIN, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        var creada = solicitar(franky, "aislamiento-1", cuerpo("uno@test.local"));
        long id = idDe(creada);

        mockMvc.perform(get("/api/v1/mail/solicitudes/" + id)
                        .header("X-Api-Key", robin))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/mail/solicitudes/" + id)
                        .header("X-Api-Key", franky))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origenApp").value("FRANKY"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.envios.total").value(1));

        // Sin ambito de consulta: 403.
        String soloEnvia = claveDe(App.FRANKY, "CORREO_ENVIAR");
        mockMvc.perform(get("/api/v1/mail/solicitudes/" + id)
                        .header("X-Api-Key", soloEnvia))
                .andExpect(status().isForbidden());
    }

    @Test
    void idempotenciaRepetirDevuelveLaMismaYContenidoDistintoEs409() throws Exception {
        String franky = claveDe(App.FRANKY, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        String cuerpoOriginal = cuerpo("idem@test.local");

        var primera = solicitar(franky, "idem-1", cuerpoOriginal);
        assertThat(primera.getResponse().getStatus()).isEqualTo(201);
        long id = idDe(primera);

        var repetida = solicitar(franky, "idem-1", cuerpoOriginal);
        assertThat(repetida.getResponse().getStatus()).isEqualTo(200);
        long idRepetida = idDe(repetida);
        assertThat(idRepetida).isEqualTo(id);

        var solicitud = solicitudesRepo.findById(id).orElseThrow();
        assertThat(enviosRepo.findByEventoId(solicitud.getEventoId())).hasSize(1);

        solicitar(franky, "idem-1", cuerpo("otro@test.local"));
        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", franky)
                        .header("Idempotency-Key", "idem-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("otro@test.local")))
                .andExpect(status().isConflict());
    }

    @Test
    void destinatariosInvalidosYFaltaIdempotenciaSon400() throws Exception {
        String franky = claveDe(App.FRANKY, "CORREO_ENVIAR", "CORREO_CONSULTAR");

        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", franky)
                        .header("Idempotency-Key", "mal-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("no-es-un-email")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", franky)
                        .header("Idempotency-Key", "mal-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("a@test.local", "b@test.local", "c@test.local",
                                "d@test.local", "e@test.local", "f@test.local")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/mail/solicitudes")
                        .header("X-Api-Key", franky)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("a@test.local")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elFalloDeTransporteNoBloqueaLaApiNiPierdeLaSolicitud() throws Exception {
        String franky = claveDe(App.FRANKY, "CORREO_ENVIAR", "CORREO_CONSULTAR");
        var creada = solicitar(franky, "fallo-transporte-1", cuerpo("fallo@test.local"));
        assertThat(creada.getResponse().getStatus()).isEqualTo(201);
        long id = idDe(creada);

        var envio = enviosRepo.findByEventoId(
                solicitudesRepo.findById(id).orElseThrow().getEventoId()).get(0);
        doThrow(new MailSendException("SMTP caido")).when(correo)
                .enviar(anyString(), anyString(), anyString());
        var trasFallo = envioService.intentar(envio);
        assertThat(trasFallo.getEstado()).isEqualTo("FALLIDO");

        // La solicitud sigue consultable y el error llega saneado, sin perderla.
        mockMvc.perform(get("/api/v1/mail/solicitudes/" + id)
                        .header("X-Api-Key", franky))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.envios.fallidos").value(1));
        assertThat(solicitudesRepo.findById(id)).isPresent();
    }
}
