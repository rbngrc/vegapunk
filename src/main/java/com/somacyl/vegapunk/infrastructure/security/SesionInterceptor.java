package com.somacyl.vegapunk.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Exige sesion autenticada en los endpoints administrativos.
 *
 * Dos mecanismos, ambos cerrados por defecto:
 * <ol>
 *   <li>la anotacion {@link RequiereSesion} en la clase o el metodo;</li>
 *   <li>los prefijos {@link #PREFIJOS_PROTEGIDOS}, por si un endpoint nuevo
 *       se olvida de anotarse.</li>
 * </ol>
 *
 * Este interceptor solo comprueba <strong>autenticacion</strong> (401). La
 * autorizacion por rol y app se calcula en los servicios con la sesion real.
 */
@Component
public class SesionInterceptor implements HandlerInterceptor {

    /** Prefijos que siempre requieren sesion. */
    public static final List<String> PREFIJOS_PROTEGIDOS = List.of(
            "/api/v1/usuarios",
            "/api/v1/roles",
            "/api/v1/admin",
            "/api/v1/auditoria");

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod metodo)) {
            return true;
        }
        if (!requiereSesion(request, metodo)) {
            return true;
        }
        if (SesionContext.actual() != null) {
            return true;
        }
        responderNoAutenticado(response);
        return false;
    }

    private boolean requiereSesion(HttpServletRequest request, HandlerMethod metodo) {
        if (metodo.hasMethodAnnotation(RequiereSesion.class)
                || metodo.getBeanType().isAnnotationPresent(RequiereSesion.class)) {
            return true;
        }
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return PREFIJOS_PROTEGIDOS.stream().anyMatch(ruta::startsWith);
    }

    private void responderNoAutenticado(HttpServletResponse response) throws java.io.IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write("{\"error\":\"No autenticado\"}");
    }
}
