package com.somacyl.vegapunk.application.auth;

import com.somacyl.vegapunk.application.notificaciones.NotificacionesEventosService;
import com.somacyl.vegapunk.application.usuario.dto.LoginRequest;
import com.somacyl.vegapunk.application.usuario.dto.LoginResponse;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class AuthService {
    private static final long TOKEN_HOURS = 12;

    private final UsuarioRepository usuarioRepository;
    private final AuthTokenJpaRepository tokenRepository;
    private final NotificacionesEventosService eventos;

    public AuthService(UsuarioRepository usuarioRepository, AuthTokenJpaRepository tokenRepository,
                       NotificacionesEventosService eventos) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.eventos = eventos;
    }

    public Optional<LoginResponse> login(LoginRequest request) {
        Optional<App> appOpt = parseApp(request.getApp());
        Optional<LoginResponse> resultado = appOpt
                .flatMap(app -> usuarioRepository.buscarPorUsernameYApp(request.getUsername(), app))
                .filter(Usuario::isActivo)
                .filter(u -> PasswordHasher.coincide(request.getPassword(), u.getPasswordHash()))
                .filter(u -> puedeIniciarEn(u.getApp(), u.getRol()))
                .map(u -> {
                    String token = crearToken(u, u.getApp());
                    return new LoginResponse(u.getUsername(), u.getRol().name(), u.getApp().name(),
                            (u.getNombre() + " " + (u.getApellidos() == null ? "" : u.getApellidos())).trim(),
                            token, u.getAlcanceJson());
                });
        if (resultado.isEmpty() && request.getUsername() != null && !request.getUsername().isBlank()) {
            // Aviso de seguridad (sin secretos): deduplicado por usuario+app.
            try {
                String appTexto = appOpt.map(App::name).orElse("DESCONOCIDA");
                eventos.publicar("SEGURIDAD", "LOGIN_FALLIDO", "WARNING", appTexto,
                        "Intento de acceso no autorizado",
                        "Se ha producido un intento de acceso no valido para el usuario "
                                + request.getUsername() + " en la aplicacion " + appTexto + ".",
                        request.getUsername(), request.getUsername(),
                        "login-fallo:" + appTexto + ":" + request.getUsername().toLowerCase());
            } catch (RuntimeException ignorada) {
                // Notificar nunca debe alterar el resultado del login.
            }
        }
        return resultado;
    }

    /**
     * La consola de administracion solo admite administradores de plataforma.
     * Un usuario de EGGHEAD con otro rol no inicia sesion: se responde 401 para
     * no revelar que la cuenta existe.
     */
    private boolean puedeIniciarEn(App app, Rol rol) {
        if (app != App.EGGHEAD) {
            return true;
        }
        return rol.esPlataforma();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> usuarioPorToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return tokenRepository.findByTokenAndRevocadoFalse(token.trim())
                .filter(t -> t.getExpiraEn().isAfter(LocalDateTime.now()))
                .flatMap(t -> usuarioRepository.buscarPorId(t.getUsuarioId())
                        .filter(u -> u.getApp() == t.getApp()))
                .filter(Usuario::isActivo);
    }

    public void logout(String token) {
        if (token == null || token.isBlank()) return;
        tokenRepository.findByTokenAndRevocadoFalse(token.trim()).ifPresent(t -> {
            t.setRevocado(true);
            tokenRepository.save(t);
        });
    }

    private String crearToken(Usuario u, App app) {
        String token = UUID.randomUUID().toString() + UUID.randomUUID().toString().replace("-", "");
        AuthTokenDbo dbo = AuthTokenDbo.builder()
                .token(token)
                .usuarioId(u.getId())
                .app(app)
                .creadoEn(LocalDateTime.now())
                .expiraEn(LocalDateTime.now().plusHours(TOKEN_HOURS))
                .revocado(false)
                .build();
        tokenRepository.save(dbo);
        return token;
    }

    /**
     * {@code null} o vacio conserva el comportamiento historico (FRANKY) por
     * compatibilidad con clientes antiguos. Una cadena que no sea un valor del
     * enum ya <strong>no</strong> se convierte silenciosamente en FRANKY:
     * devuelve vacio y el login responde 401.
     */
    private Optional<App> parseApp(String app) {
        if (app == null || app.isBlank()) return Optional.of(App.FRANKY);
        try {
            return Optional.of(App.valueOf(app.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
