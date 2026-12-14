package com.somacyl.vegapunk.application.auth;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.io.Console;
import java.util.Arrays;

/**
 * Alta segura del primer administrador de una aplicacion.
 *
 * <p>Solo se activa con {@code --egghead.bootstrap=true}. No arranca nunca de
 * forma automatica y no existe ninguna contrasena por defecto: la clave se lee
 * de la variable de entorno {@code EGGHEAD_BOOTSTRAP_PASSWORD} o de la consola
 * interactiva, nunca de argumentos de linea de comandos (quedarian en el
 * historial) ni del repositorio.</p>
 *
 * <pre>
 * set EGGHEAD_BOOTSTRAP_PASSWORD=...
 * mvn spring-boot:run -Dspring-boot.run.arguments=\
 *   "--egghead.bootstrap=true --egghead.bootstrap.username=admin --server.port=0"
 * </pre>
 *
 * <p>{@code --server.port=0} permite ejecutarlo sin parar la instancia en
 * marcha: usa un puerto efimero, crea la cuenta y se cierra solo.</p>
 */
@Component
@ConditionalOnProperty(name = "egghead.bootstrap", havingValue = "true")
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final BootstrapAdminService servicio;
    private final ApplicationContext contexto;

    @Value("${egghead.bootstrap.username:}") private String username;
    @Value("${egghead.bootstrap.email:}") private String email;
    @Value("${egghead.bootstrap.app:EGGHEAD}") private String appTexto;

    public BootstrapAdminRunner(BootstrapAdminService servicio, ApplicationContext contexto) {
        this.servicio = servicio;
        this.contexto = contexto;
    }

    @Override
    public void run(ApplicationArguments args) {
        App app = parseApp(appTexto);
        String password = leerPassword();

        if (servicio.yaExisteAdministradorDe(app)) {
            log.error("Ya existe un administrador de {}: el bootstrap queda cerrado. "
                    + "Use la consola normal para gestionar cuentas.", app);
            throw new IllegalStateException("Bootstrap ya consumido para " + app);
        }

        Usuario creado = servicio.crearAdministrador(app, username, email, password);
        password = null;

        log.info("Bootstrap completado: usuario '{}' con rol {} en {} (email {}).",
                creado.getUsername(), creado.getRol(), creado.getApp(), creado.getEmail());
        log.info("El servidor se cierra. Arranque Vegapunk sin --egghead.bootstrap para usarlo.");

        int codigo = SpringApplication.exit(contexto);
        System.exit(codigo);
    }

    private App parseApp(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta --egghead.bootstrap.app");
        }
        try {
            return App.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Aplicacion desconocida: " + valor + " (use EGGHEAD, FRANKY o ROBIN)");
        }
    }

    private String leerPassword() {
        String desdeEntorno = System.getenv("EGGHEAD_BOOTSTRAP_PASSWORD");
        if (desdeEntorno != null && !desdeEntorno.isBlank()) {
            return desdeEntorno;
        }
        Console consola = System.console();
        if (consola != null) {
            char[] oculta = consola.readPassword("Nueva contrasena (no se mostrara): ");
            if (oculta == null) {
                throw new IllegalStateException("No se ha leido ninguna contrasena");
            }
            try {
                return new String(oculta);
            } finally {
                Arrays.fill(oculta, '\0');
            }
        }
        throw new IllegalStateException(
                "No hay consola interactiva. Exporte la variable de entorno "
                        + "EGGHEAD_BOOTSTRAP_PASSWORD antes de arrancar; no la pase como "
                        + "argumento de linea de comandos porque quedaria en el historial.");
    }
}
