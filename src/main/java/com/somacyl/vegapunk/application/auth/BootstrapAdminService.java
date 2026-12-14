package com.somacyl.vegapunk.application.auth;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

/**
 * Alta del primer administrador de una aplicacion.
 *
 * <p>Procedimiento de bootstrap de una sola vez: solo se puede invocar mientras
 * la aplicacion <strong>no tenga</strong> ningun rol administrativo, de modo que
 * una vez creado el primer administrador el mecanismo queda cerrado para
 * siempre. La contrasena la aporta quien ejecuta el alta (variable de entorno o
 * consola); <strong>nunca</strong> hay una clave por defecto ni ninguna
 * credencial en el codigo.</p>
 */
@Service
@Transactional
public class BootstrapAdminService {

    private final UsuarioRepository usuarios;

    public BootstrapAdminService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    /**
     * Crea el administrador de la aplicacion indicada.
     *
     * @throws IllegalArgumentException si los datos no son validos o ya existe
     *     un administrador para esa aplicacion.
     */
    public Usuario crearAdministrador(App app, String username, String email, String password) {
        Rol rolAdmin = rolAdministrativoDe(app);

        if (yaExisteAdministradorDe(app)) {
            throw new IllegalArgumentException(
                    "Ya existe un administrador de " + app + ": el bootstrap queda cerrado");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio");
        }
        String usuario = username.trim();
        if (usuario.length() > 50) {
            throw new IllegalArgumentException("El nombre de usuario no puede superar 50 caracteres");
        }
        if (usuarios.existePorUsernameYApp(usuario, app)) {
            throw new IllegalArgumentException("El nombre de usuario ya existe en " + app);
        }

        String correo = (email == null || email.isBlank())
                ? usuario + "@" + app.name().toLowerCase() + ".local"
                : email.trim();
        if (usuarios.existePorEmailYApp(correo, app)) {
            throw new IllegalArgumentException("El email ya existe en " + app);
        }

        PasswordHasher.exigirLongitudValida(password);
        if (ContrasenasProhibidas.esProhibida(password)) {
            throw new IllegalArgumentException(
                    "Esa contrasena es predecible: elija otra distinta");
        }
        if (password.trim().equalsIgnoreCase(usuario)) {
            throw new IllegalArgumentException(
                    "La contrasena no puede ser el nombre de usuario");
        }

        Usuario nuevo = Usuario.crearNuevo(usuario, correo, PasswordHasher.hash(password),
                usuario, "", rolAdmin, app);
        return usuarios.guardar(nuevo);
    }

    /** Si la aplicacion ya tiene administrador, el bootstrap no debe usarse. */
    public boolean yaExisteAdministradorDe(App app) {
        Rol rolAdmin = rolAdministrativoDe(app);
        return usuarios.listarTodos().stream()
                .anyMatch(u -> u.getApp() == app && u.getRol() == rolAdmin);
    }

    /** Unico rol administrativo definido para la aplicacion. */
    public Rol rolAdministrativoDe(App app) {
        return Arrays.stream(Rol.values())
                .filter(rol -> rol.esAdminDe(app))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "La aplicacion " + app + " no tiene rol administrativo definido"));
    }
}
