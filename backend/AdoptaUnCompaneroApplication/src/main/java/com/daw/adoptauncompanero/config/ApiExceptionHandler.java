package com.daw.adoptauncompanero.config;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Respuestas de error consistentes para que el frontend pueda mostrar mensajes
 * claros sin filtrar trazas internas.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> responseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(error(status.value(), mensajeSeguro(ex.getReason(), status.getReasonPhrase())));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> dataAccess(DataAccessException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error(400, "No se pudo completar la operación con la base de datos."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> illegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(error(400, mensajeSeguro(ex.getMessage(), "La petición no es válida.")));
    }

    private Map<String, Object> error(int status, String mensaje) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("status", status);
        body.put("mensaje", mensaje);
        body.put("error", mensaje);
        body.put("timestamp", LocalDateTime.now().toString());
        return body;
    }

    private String mensajeSeguro(String mensaje, String defecto) {
        if (mensaje == null || mensaje.isBlank()) return defecto;
        String limpio = mensaje.replaceAll("[\\r\\n\\t]+", " ").trim();
        return limpio.length() > 260 ? limpio.substring(0, 260) + "..." : limpio;
    }
}
