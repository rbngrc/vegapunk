package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.notificaciones.ConflictoIdempotenciaException;
import com.somacyl.vegapunk.application.notificaciones.LimiteExcedidoException;
import com.somacyl.vegapunk.application.seguridad.CredencialInvalidaException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.validation.FieldError;

import jakarta.validation.ConstraintViolationException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Maneja las excepciones de validacion de @Valid / @Validated.
     * Devuelve un 400 Bad Request con una lista de los campos que fallaron y sus mensajes.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", System.currentTimeMillis());
        body.put("status", status.value());

        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.toList());

        body.put("errors", errors);
        return new ResponseEntity<>(body, headers, status);
    }

    /** La sesion no tiene privilegios para la operacion solicitada. */
    @ExceptionHandler(value = {AutorizacionDenegadaException.class})
    protected ResponseEntity<Object> handleForbidden(AutorizacionDenegadaException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", String.valueOf(ex.getMessage()));
        return new ResponseEntity<>(bodyOfResponse, HttpStatus.FORBIDDEN);
    }

    /** Credencial tecnica no valida: mensaje generico, sin revelar si el identificador existe. */
    @ExceptionHandler(value = {CredencialInvalidaException.class})
    protected ResponseEntity<Object> handleCredencialInvalida(CredencialInvalidaException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", "Credencial tecnica no valida");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(bodyOfResponse);
    }

    /** Misma clave de idempotencia con contenido distinto: 409. */
    @ExceptionHandler(value = {ConflictoIdempotenciaException.class})
    protected ResponseEntity<Object> handleConflictoIdempotencia(ConflictoIdempotenciaException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", String.valueOf(ex.getMessage()));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(bodyOfResponse);
    }

    /** Limite de solicitudes por aplicacion alcanzado: 429. */
    @ExceptionHandler(value = {LimiteExcedidoException.class})
    protected ResponseEntity<Object> handleLimiteExcedido(LimiteExcedidoException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", String.valueOf(ex.getMessage()));
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(bodyOfResponse);
    }

    /**
     * Validacion con grupos ({@code @Validated(Creacion.class)}). Se responde
     * 400 con el listado de campos, igual que en la validacion de
     * {@code @Valid}, en lugar de dejar que escape como 500.
     */
    @ExceptionHandler(value = {ConstraintViolationException.class})
    protected ResponseEntity<Object> handleConstraintViolation(
            ConstraintViolationException ex, WebRequest request) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", System.currentTimeMillis());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("errors", ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.toList()));
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    /**
     * Maneja los errores de conflicto (ej. la regla de negocio que creamos).
     * Devuelve un 409 Conflict.
     */
    @ExceptionHandler(value = { IllegalStateException.class })
    protected ResponseEntity<Object> handleConflict(IllegalStateException ex, WebRequest request) {
        log.warn("Conflicto en {} {}: {}",
                request.getDescription(false), ex.getClass().getName(), ex.getMessage(), ex);
        Map<String, String> bodyOfResponse = Map.of("error", String.valueOf(ex.getMessage()));
        return new ResponseEntity<>(bodyOfResponse, HttpStatus.CONFLICT);
    }

    /**
     * Maneja errores de argumentos invalidos (ej. WKT mal formado).
     * Devuelve un 400 Bad Request.
     */
    @ExceptionHandler(value = { IllegalArgumentException.class })
    protected ResponseEntity<Object> handleBadRequest(IllegalArgumentException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", String.valueOf(ex.getMessage()));
        return ResponseEntity.badRequest().body(bodyOfResponse);
    }
}
