package com.somacyl.vegapunk.application.auth;

import com.somacyl.vegapunk.application.usuario.dto.LoginRequest;
import com.somacyl.vegapunk.application.usuario.dto.LoginResponse;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.auth.AuthTokenJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class AuthService {
    private static final long TOKEN_HOURS = 12;

    private final UsuarioRepository usuarioRepository;
    private final AuthTokenJpaRepository tokenRepository;

    public AuthService(UsuarioRepository usuarioRepository, AuthTokenJpaRepository tokenRepository) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
    }

    public Optional<LoginResponse> login(LoginRequest request) {
        App app = parseApp(request.getApp());
        return usuarioRepository.buscarPorUsernameYApp(request.getUsername(), app)
                .filter(Usuario::isActivo)
                .filter(u -> matches(request.getPassword(), u.getPasswordHash()))
                .map(u -> {
                    String token = crearToken(u, app);
                    return new LoginResponse(u.getUsername(), u.getRol().name(), app.name(),
                            (u.getNombre() + " " + (u.getApellidos() == null ? "" : u.getApellidos())).trim(), token, u.getAlcanceJson());
                });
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

    private App parseApp(String app) {
        if (app == null || app.isBlank()) return App.FRANKY;
        try { return App.valueOf(app.trim().toUpperCase()); }
        catch (Exception e) { return App.FRANKY; }
    }

    private boolean matches(String raw, String hash) {
        return hashPassword(raw).equals(hash);
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
