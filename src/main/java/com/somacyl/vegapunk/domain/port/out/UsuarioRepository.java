package com.somacyl.vegapunk.domain.port.out;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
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

    /**
     * Listado filtrado en base de datos. Un parametro {@code null} significa
     * "sin filtro" para ese campo; la busqueda {@code q} casa con username,
     * email, nombre o apellidos.
     */
    List<Usuario> listarFiltrados(App app, Rol rol, Boolean activo, String busqueda);

    void eliminar(Long id);
    boolean existePorUsername(String username);
    boolean existePorEmail(String email);
    boolean existePorUsernameYApp(String username, App app);
    boolean existePorEmailYApp(String email, App app);
}
