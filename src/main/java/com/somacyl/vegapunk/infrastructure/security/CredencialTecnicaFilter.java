package com.somacyl.vegapunk.infrastructure.security;

import com.somacyl.vegapunk.application.seguridad.CredencialInvalidaException;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService;
import com.somacyl.vegapunk.application.seguridad.CredencialesTecnicasService.CredencialValidada;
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
 * Autentica credenciales tecnicas de aplicacion (cabecera
 * {@code X-Api-Key: <identificador>.<secreto>}).
 *
 * <p>Es independiente de {@link AuthTokenFilter}: nunca crea sesion de usuario,
 * solo fija {@link CredencialTecnicaContext}. Si la cabecera viene y no valida,
 * responde 401 sin pasar la peticion. Si no viene, no hace nada (la peticion
 * sigue el flujo normal de sesion de usuario o publica).</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class CredencialTecnicaFilter extends OncePerRequestFilter {

    public static final String CABECERA = "X-Api-Key";

    private final CredencialesTecnicasService credenciales;

    public CredencialTecnicaFilter(CredencialesTecnicasService credenciales) {
        this.credenciales = credenciales;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        String valor = peticion.getHeader(CABECERA);
        if (valor == null || valor.isBlank()) {
            cadena.doFilter(peticion, respuesta);
            return;
        }
        try {
            int punto = valor.indexOf('.');
            if (punto <= 0 || punto == valor.length() - 1) {
                throw new CredencialInvalidaException();
            }
            String identificador = valor.substring(0, punto);
            String secreto = valor.substring(punto + 1);
            CredencialValidada validada = credenciales.validar(identificador, secreto);
            CredencialTecnicaContext.establecer(validada);
            try {
                respuesta.setHeader("Cache-Control", "no-store");
                cadena.doFilter(peticion, respuesta);
            } finally {
                CredencialTecnicaContext.limpiar();
            }
        } catch (CredencialInvalidaException e) {
            respuesta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            respuesta.setHeader("Cache-Control", "no-store");
            respuesta.setContentType("application/json");
            respuesta.getWriter().write("{\"error\":\"Credencial tecnica no valida\"}");
        }
    }
}
