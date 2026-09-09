package com.somacyl.vegapunk.infrastructure.adapters.in.web.exception;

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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Maneja las excepciones de validación de @Valid.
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

    /**
     * Maneja los errores de conflicto (ej. la regla de negocio que creamos).
     * Devuelve un 409 Conflict.
     */
    @ExceptionHandler(value = { IllegalStateException.class })
    protected ResponseEntity<Object> handleConflict(IllegalStateException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", ex.getMessage());
        return new ResponseEntity<>(bodyOfResponse, HttpStatus.CONFLICT);
    }

    /**
     * Maneja errores de argumentos inválidos (ej. WKT mal formado).
     * Devuelve un 400 Bad Request.
     */
    @ExceptionHandler(value = { IllegalArgumentException.class })
    protected ResponseEntity<Object> handleBadRequest(IllegalArgumentException ex, WebRequest request) {
        Map<String, String> bodyOfResponse = Map.of("error", ex.getMessage());
        return ResponseEntity.badRequest().body(bodyOfResponse);
    }
}