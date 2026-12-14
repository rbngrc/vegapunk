package com.somacyl.vegapunk.infrastructure.adapters.in.web.notificaciones;

import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.notificaciones.CorreoSender;
import com.somacyl.vegapunk.application.notificaciones.DestinatariosService;
import com.somacyl.vegapunk.application.notificaciones.EnvioNotificacionesService;
import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.application.seguridad.AuditoriaService;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.usuario.UsuarioApplicationService;
import com.somacyl.vegapunk.application.usuario.dto.UsuarioRequest;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.DestinatarioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EnvioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.notificaciones.EventoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.AuditoriaJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.MailSendException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * Notificaciones: destinatarios, verificacion, preferencias, deduplicacion,
 * reintentos y funcionamiento sin SMTP. El CorreoSender es un doble: nunca
 * se envia correo real ni se toca un destinatario real en estos tests.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-notificaciones;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class NotificacionesTest {

    @MockBean
    private CorreoSender correo;

    @Autowired private DestinatariosService destinatarios;
    @Autowired private NotificacionesEventosService eventos;
    @Autowired private EnvioNotificacionesService envioService;
    @Autowired private UsuarioApplicationService usuariosService;
    @Autowired private DestinatarioJpaRepository destinatariosRepo;
    @Autowired private EventoJpaRepository eventosRepo;
    @Autowired private EnvioJpaRepository enviosRepo;
    @Autowired private AuditoriaJpaRepository auditoriaRepo;

    private final Sesion plataforma = new Sesion(999L, "platnotif", Rol.EGGHEAD_ADMIN, App.EGGHEAD, null);

    @BeforeEach
    void smtpActivoPorDefecto() {
        Mockito.reset(correo);
        when(correo.configurado()).thenReturn(true);
        when(correo.info()).thenReturn(new CorreoSender.Info(true, "mail.test", 587,
                "noreply@test.local", true, false));
    }

    @Test
    void crearDestinatarioGeneraTokenDeVerificacionYEnvio() {
        var dto = destinatarios.crear(plataforma, "admin1@test.local", "Admin 1", false);

        assertThat(dto.verificado()).isFalse();
        var dbo = destinatariosRepo.findByEmailIgnoreCase("admin1@test.local").orElseThrow();
        assertThat(dbo.getVerificacionTokenHash()).isNotBlank();
        assertThat(dbo.getVerificacionExpiraEn()).isAfter(LocalDateTime.now());

        // El envio de verificacion de ESTE destinatario (la BBDD se comparte
        // entre tests de la clase).
        var envios = eventosRepo.findAll().stream()
                .filter(e -> e.getTipo().equals("VERIFICACION_DESTINATARIO"))
                .flatMap(e -> enviosRepo.findByEventoId(e.getId()).stream())
                .filter(en -> en.getDestinatarioId().equals(dto.id()))
                .toList();
        assertThat(envios).hasSize(1);
        assertThat(envios.get(0).getEstado()).isEqualTo("PENDIENTE");
    }

    @Test
    void verificarPorTokenAceptaElCorrectoYRechazaElIncorrecto() {
        destinatarios.crear(plataforma, "admin2@test.local", null, false);
        var dbo = destinatariosRepo.findByEmailIgnoreCase("admin2@test.local").orElseThrow();
        // Simulamos el token recibido por correo fijando su hash.
        dbo.setVerificacionTokenHash(PasswordHasher.hash("token-de-verificacion"));
        dbo.setVerificacionExpiraEn(LocalDateTime.now().plusDays(1));
        destinatariosRepo.save(dbo);

        assertThatThrownBy(() -> destinatarios.verificarPorToken("admin2@test.local", "mal"))
                .isInstanceOf(IllegalArgumentException.class);

        destinatarios.verificarPorToken("admin2@test.local", "token-de-verificacion");
        assertThat(destinatariosRepo.findByEmailIgnoreCase("admin2@test.local").orElseThrow()
                .getVerificadoEn()).isNotNull();
    }

    @Test
    void preferenciasYSeveridadDecidenQuienRecibe() {
        var principal = destinatarios.crear(plataforma, "principal@test.local", null, true);
        var extra = destinatarios.crear(plataforma, "extra@test.local", null, false);
        destinatarios.marcarVerificado(plataforma, extra.id());
        destinatarios.fijarPreferencias(plataforma, extra.id(), List.of(
                new DestinatariosService.PreferenciaDto("USUARIOS", "WARNING", true)));

        // Con la BBDD compartida entre tests, comprobamos sobre los eventos
        // devueltos por publicar(): el INFO no llega al extra y el WARNING si.
        Long eventoInfoId = eventos.publicar("USUARIOS", "USUARIO_CREADO", "INFO", "FRANKY", "Info",
                "desc", "actor", null, null);
        assertThat(enviosRepo.findByEventoId(eventoInfoId))
                .extracting(e -> e.getDestinatarioId())
                .contains(principal.id())
                .doesNotContain(extra.id());

        Long eventoWarningId = eventos.publicar("USUARIOS", "USUARIO_CREADO", "WARNING", "FRANKY", "Aviso",
                "desc", "actor", null, "pref-warning-test");
        assertThat(eventoWarningId).isNotNull();
        assertThat(enviosRepo.findByEventoId(eventoWarningId))
                .extracting(e -> e.getDestinatarioId())
                .contains(principal.id(), extra.id());
    }

    @Test
    void deduplicacionEvitaCorreosRepetidos() {
        Long primero = eventos.publicar("PLATAFORMA", "APLICACION_CAIDA", "CRITICAL", "ROBIN",
                "Caida", "desc", "monitor", "ROBIN", "app-caida:ROBIN");
        Long segundo = eventos.publicar("PLATAFORMA", "APLICACION_CAIDA", "CRITICAL", "ROBIN",
                "Caida", "desc", "monitor", "ROBIN", "app-caida:ROBIN");

        assertThat(primero).isNotNull();
        assertThat(segundo).isNull();
        assertThat(eventosRepo.findByDedupeClaveAndMomentoAfter("app-caida:ROBIN",
                LocalDateTime.now().minusMinutes(5))).hasSize(1);
    }

    @Test
    void reintentoTrasFalloSmtpYEnvioPosterior() {
        eventos.publicar("PLATAFORMA", "APLICACION_CAIDA", "CRITICAL", "FRANKY",
                "Caida", "desc", "monitor", "FRANKY", null);
        // Sin destinatarios aun no hay envios: creamos uno forzado.
        var dest = destinatarios.crear(plataforma, "retry@test.local", null, false);
        var evento = eventos.crearEvento("PLATAFORMA", "PRUEBA_REINTENTO", "ERROR", "FRANKY",
                "Prueba", "desc", "test", null);
        var envio = eventos.crearEnvioForzado(evento.getId(), dest.id());

        doThrow(new MailSendException("SMTP caido")).when(correo).enviar(anyString(), anyString(), anyString());
        var trasFallo = envioService.intentar(envio);
        assertThat(trasFallo.getEstado()).isEqualTo("FALLIDO");
        assertThat(trasFallo.getIntentos()).isEqualTo(1);
        assertThat(trasFallo.getProximoIntentoEn()).isNotNull();
        assertThat(trasFallo.getUltimoError()).contains("SMTP caido");

        Mockito.reset(correo);
        when(correo.configurado()).thenReturn(true);
        var trasOk = envioService.intentar(trasFallo);
        assertThat(trasOk.getEstado()).isEqualTo("ENVIADO");
        assertThat(trasOk.getEnviadoEn()).isNotNull();
    }

    @Test
    void sinSmtpElEventoQuedaRegistradoComoNoConfigurado() {
        when(correo.configurado()).thenReturn(false);
        var dest = destinatarios.crear(plataforma, "principal2@test.local", null, true);

        eventos.publicar("SEGURIDAD", "LOGIN_FALLIDO", "WARNING", "FRANKY", "Acceso",
                "desc", "alguien", "alguien", null);

        var evento = eventosRepo.findAll().stream()
                .filter(e -> e.getTipo().equals("LOGIN_FALLIDO")).findFirst().orElseThrow();
        var envios = enviosRepo.findByEventoId(evento.getId());
        assertThat(envios).hasSize(1);
        assertThat(envios.get(0).getEstado()).isEqualTo("NO_CONFIGURADO");
        assertThat(envios.get(0).getDestinatarioId()).isEqualTo(dest.id());

        var prueba = destinatarios.enviarPrueba(plataforma, dest.id());
        assertThat(prueba.enviado()).isFalse();
        assertThat(prueba.estado()).isEqualTo("NO_CONFIGURADO");
        assertThat(prueba.mensaje()).contains("SMTP no configurado");
    }

    @Test
    void crearUsuarioGeneraAuditoriaYEvento() {
        UsuarioRequest request = new UsuarioRequest();
        request.setUsername("notif-user");
        request.setEmail("notif-user@franky.local");
        request.setPassword("clave-secreta-1");
        request.setNombre("U");
        request.setApellidos("N");
        request.setRol("CAMIONERO");
        request.setApp("FRANKY");

        usuariosService.crear(plataforma, request);

        assertThat(auditoriaRepo.findAllByOrderByMomentoDesc(
                org.springframework.data.domain.PageRequest.of(0, 50)).getContent())
                .anyMatch(a -> a.getAccion().equals("USUARIO_CREADO")
                        && "notif-user".equals(a.getEntidadId()));
        assertThat(eventosRepo.findAll()).anyMatch(e -> e.getTipo().equals("USUARIO_CREADO")
                && e.getDescripcion().contains("notif-user")
                && !e.getDescripcion().contains("clave-secreta-1"));
    }

    @Test
    void correoDePruebaConSmtpEnviado() {
        var dest = destinatarios.crear(plataforma, "prueba@test.local", null, false);
        var resultado = destinatarios.enviarPrueba(plataforma, dest.id());
        assertThat(resultado.enviado()).isTrue();
        assertThat(resultado.estado()).isEqualTo("ENVIADO");
    }
}
