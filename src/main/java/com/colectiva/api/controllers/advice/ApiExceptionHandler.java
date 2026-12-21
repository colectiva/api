package com.colectiva.api.controllers.advice;

import com.colectiva.api.models.exceptions.ResourceAlreadyExistsException;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Traduce las excepciones propias a respuestas JSON {"error": "..."}.
 * Solo aplica a los controladores de este proyecto: los de Spring Data REST
 * y las ResponseStatusException siguen con su manejo habitual.
 */
@RestControllerAdvice(basePackages = "com.colectiva.api.controllers")
public class ApiExceptionHandler {

    @ExceptionHandler({ResourceNotFoundException.class, EntityNotFoundException.class})
    public ResponseEntity<Map<String, String>> notFound(RuntimeException e) {
        return error(HttpStatus.NOT_FOUND, e, "Recurso no encontrado");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return error(HttpStatus.BAD_REQUEST, e, "Solicitud inválida");
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> conflict(ResourceAlreadyExistsException e) {
        return error(HttpStatus.CONFLICT, e, "El recurso ya existe");
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, Exception e, String fallback) {
        String message = e.getMessage() == null || e.getMessage().isBlank() ? fallback : e.getMessage();
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
