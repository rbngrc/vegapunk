package com.somacyl.vegapunk.infrastructure.security;

import com.somacyl.vegapunk.application.auth.AuthService;
import com.somacyl.vegapunk.application.auth.Sesion;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Resuelve el token {@code Authorization: Bearer} y lo convierte en una
 * {@link Sesion} para el resto de la peticion.
 *
 * Este filtro solo <strong>resuelve</strong> la sesion; no decide nada. La
 * decision de autorizacion la toma {@link SesionInterceptor} y los servicios.
 * Si el token no existe, es invalido o ha caducado, simplemente no hay sesion.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthTokenFilter extends OncePerRequestFilter {

    private final AuthService authService;

    public AuthTokenFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        SesionContext.limpiar();
        try {
            extraerToken(request)
                    .flatMap(authService::usuarioPorToken)
                    .ifPresent(u -> SesionContext.establecer(new Sesion(
                            u.getId(), u.getUsername(), u.getRol(), u.getApp(), u.getAlcanceJson())));
            filterChain.doFilter(request, response);
        } finally {
            SesionContext.limpiar();
        }
    }

    private java.util.Optional<String> extraerToken(HttpServletRequest request) {
        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || cabecera.isBlank()) {
            return java.util.Optional.empty();
        }
        String valor = cabecera.startsWith("Bearer ") ? cabecera.substring(7) : cabecera;
        valor = valor.trim();
        return valor.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(valor);
    }
}
