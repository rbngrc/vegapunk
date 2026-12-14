package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository {
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorId(Long id);
    Optional<Usuario> buscarPorUsername(String username);
    Optional<Usuario> buscarPorEmail(String email);
    Optional<Usuario> buscarPorUsernameYApp(String username, App app);
    Optional<Usuario> buscarPorEmailYApp(String email, App app);
    List<Usuario> listarTodos();
    void eliminar(Long id);
    boolean existePorUsername(String username);
    boolean existePorEmail(String email);
    boolean existePorUsernameYApp(String username, App app);
    boolean existePorEmailYApp(String email, App app);
}
