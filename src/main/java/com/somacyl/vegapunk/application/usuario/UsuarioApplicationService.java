package com.somacyl.vegapunk.application.usuario;

import com.somacyl.vegapunk.application.usuario.dto.*;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class UsuarioApplicationService {
    private final UsuarioRepository repository;

    public UsuarioApplicationService(UsuarioRepository repository) {
        this.repository = repository;
    }

    public UsuarioResponse crear(UsuarioRequest request) {
        App app = parseApp(request.getApp());
        Rol rol = Rol.valueOf(request.getRol());
        validarRolApp(rol, app);
        if (repository.existePorUsernameYApp(request.getUsername(), app)) {
            throw new IllegalArgumentException("El nombre de usuario ya existe en esa aplicación");
        }
        if (repository.existePorEmailYApp(request.getEmail(), app)) {
            throw new IllegalArgumentException("El email ya existe en esa aplicación");
        }
        String hash = hashPassword(request.getPassword());
        Usuario usuario = Usuario.crearNuevo(request.getUsername(), request.getEmail(), hash,
                request.getNombre(), request.getApellidos(), rol, app);
        return toResponse(repository.guardar(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return repository.listarTodos().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long id) {
        return repository.buscarPorId(id).map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
    }

    public UsuarioResponse actualizar(Long id, UsuarioRequest request) {
        Usuario usuario = repository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Rol rol = Rol.valueOf(request.getRol());
        validarRolApp(rol, usuario.getApp());
        usuario.actualizarDatos(request.getNombre(), request.getApellidos(), request.getEmail(), rol);
        return toResponse(repository.guardar(usuario));
    }

    public void eliminar(Long id) {
        repository.eliminar(id);
    }

    public void cambiarEstado(Long id, boolean activo) {
        Usuario usuario = repository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (activo) usuario.activar();
        else usuario.desactivar();
        repository.guardar(usuario);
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

    private App parseApp(String app) {
        if (app == null || app.isBlank()) return App.FRANKY;
        return App.valueOf(app.trim().toUpperCase());
    }

    private void validarRolApp(Rol rol, App app) {
        boolean robin = rol.name().startsWith("ROBIN_");
        if (app == App.ROBIN && !robin) throw new IllegalArgumentException("Rol no válido para ROBIN");
        if (app == App.FRANKY && robin) throw new IllegalArgumentException("Rol no válido para FRANKY");
    }

    private UsuarioResponse toResponse(Usuario u) {
        UsuarioResponse r = new UsuarioResponse();
        r.setId(u.getId());
        r.setUsername(u.getUsername());
        r.setEmail(u.getEmail());
        r.setNombre(u.getNombre());
        r.setApellidos(u.getApellidos());
        r.setRol(u.getRol().name());
        r.setApp(u.getApp() != null ? u.getApp().name() : App.FRANKY.name());
        r.setActivo(u.isActivo());
        r.setAlcanceJson(u.getAlcanceJson());
        r.setFechaCreacion(u.getFechaCreacion());
        return r;
    }
}
