package com.daw.adoptauncompanero.controladores.rest;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint ligero de diagnóstico para comprobar rápidamente que backend y base de
 * datos responden sin tocar funcionalidades del proyecto.
 */
@RestController
@RequestMapping("/api/health")
public class HealthRestController {

    private final JdbcTemplate jdbcTemplate;

    public HealthRestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("app", "AdoptaUnCompaneroApplication");
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("database", comprobarBaseDatos());
        return ResponseEntity.ok(body);
    }

    private Map<String, Object> comprobarBaseDatos() {
        Map<String, Object> db = new LinkedHashMap<>();
        try {
            Integer ping = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            db.put("ok", ping != null && ping == 1);
            db.put("mensaje", "Conexión activa");
        } catch (Exception e) {
            db.put("ok", false);
            db.put("mensaje", "No se pudo comprobar la base de datos");
        }
        return db;
    }
}
