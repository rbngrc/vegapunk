package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.usuario;

import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.usuario.UsuarioDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.usuario.UsuarioJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.usuario.UsuarioMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class UsuarioRepositoryAdapter implements UsuarioRepository {
    private final UsuarioJpaRepository jpaRepository;
    private final UsuarioMapper mapper;

    public UsuarioRepositoryAdapter(UsuarioJpaRepository jpaRepository, UsuarioMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        return mapper.toDomain(jpaRepository.save(mapper.toDbo(usuario)));
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorUsername(String username) {
        return jpaRepository.findByUsername(username).map(mapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return jpaRepository.findByEmail(email).map(mapper::toDomain);
    }

    @Override
    public List<Usuario> listarTodos() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Usuario> listarFiltrados(App app, Rol rol, Boolean activo, String busqueda) {
        Specification<UsuarioDbo> spec = (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (app != null) predicados.add(cb.equal(root.get("app"), app));
            if (rol != null) predicados.add(cb.equal(root.get("rol"), rol));
            if (activo != null) predicados.add(cb.equal(root.get("activo"), activo));
            if (busqueda != null && !busqueda.isBlank()) {
                String patron = "%" + busqueda.trim().toLowerCase() + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("username")), patron),
                        cb.like(cb.lower(root.get("email")), patron),
                        cb.like(cb.lower(root.get("nombre")), patron),
                        cb.like(cb.lower(root.get("apellidos")), patron)));
            }
            return cb.and(predicados.toArray(new Predicate[0]));
        };
        return jpaRepository.findAll(spec).stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public void eliminar(Long id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public Optional<Usuario> buscarPorUsernameYApp(String username, App app) {
        return jpaRepository.findByUsernameAndApp(username, app).map(mapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorEmailYApp(String email, App app) {
        return jpaRepository.findByEmailAndApp(email, app).map(mapper::toDomain);
    }

    @Override
    public boolean existePorUsername(String username) {
        return jpaRepository.existsByUsername(username);
    }

    @Override
    public boolean existePorEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public boolean existePorUsernameYApp(String username, App app) {
        return jpaRepository.existsByUsernameAndApp(username, app);
    }

    @Override
    public boolean existePorEmailYApp(String email, App app) {
        return jpaRepository.existsByEmailAndApp(email, app);
    }
}
