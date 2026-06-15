package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.PostConstruct;

@RestController
@RequestMapping("/api/foro/privado/solicitudes")
@CrossOrigin(origins = "http://localhost:5173")
public class ForoSolicitudesPrivadoRestController {

    private final JdbcTemplate jdbcTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    public ForoSolicitudesPrivadoRestController(
            JdbcTemplate jdbcTemplate,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.messagingTemplate = messagingTemplate;
    }

    @PostConstruct
    public void init() {
        crearTablaSiNoExiste();
    }

    private void crearTablaSiNoExiste() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS foro_solicitudes_privado (
                    id_solicitud BIGINT AUTO_INCREMENT PRIMARY KEY,
                    id_solicitante INT NOT NULL,
                    id_destinatario INT NOT NULL,
                    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
                    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    fecha_respuesta TIMESTAMP NULL,
                    UNIQUE KEY uk_foro_solicitud_pareja (id_solicitante, id_destinatario),
                    INDEX idx_foro_solicitud_destino (id_destinatario, estado),
                    INDEX idx_foro_solicitud_origen (id_solicitante, estado)
                )
                """);
    }

    @GetMapping
    public ResponseEntity<?> listar(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        }

        crearTablaSiNoExiste();

        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        List<Map<String, Object>> recibidas = jdbcTemplate.queryForList("""
                SELECT
                    s.id_solicitud AS idSolicitud,
                    s.id_solicitante AS idSolicitante,
                    s.id_destinatario AS idDestinatario,
                    s.estado,
                    s.fecha,
                    s.fecha_respuesta AS fechaRespuesta,
                    u.nombre AS nombre,
                    fp.foto_perfil AS fotoPerfil,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin
                FROM foro_solicitudes_privado s
                JOIN usuarios u ON u.id_usuario = s.id_solicitante
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                WHERE s.id_destinatario = ?
                ORDER BY s.fecha DESC
                """, idActual);

        List<Map<String, Object>> enviadas = jdbcTemplate.queryForList("""
                SELECT
                    s.id_solicitud AS idSolicitud,
                    s.id_solicitante AS idSolicitante,
                    s.id_destinatario AS idDestinatario,
                    s.estado,
                    s.fecha,
                    s.fecha_respuesta AS fechaRespuesta,
                    u.nombre AS nombre,
                    fp.foto_perfil AS fotoPerfil,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin
                FROM foro_solicitudes_privado s
                JOIN usuarios u ON u.id_usuario = s.id_destinatario
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                WHERE s.id_solicitante = ?
                ORDER BY s.fecha DESC
                """, idActual);

        return ResponseEntity.ok(Map.of(
                "recibidas", recibidas.stream().map(this::normalizarSolicitud).toList(),
                "enviadas", enviadas.stream().map(this::normalizarSolicitud).toList(),
                "pendientes", recibidas.stream().filter(s -> "PENDIENTE".equals(toStringOrEmpty(s.get("estado")))).count()
        ));
    }

    @PostMapping("/{idUsuario}")
    public ResponseEntity<?> solicitar(
            @PathVariable Integer idUsuario,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        }

        try {
            crearTablaSiNoExiste();

            Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
            Map<String, Object> destino = obtenerUsuarioPorId(idUsuario);
            Integer idActual = toInteger(actual.get("idUsuario"));

            if (Objects.equals(idActual, idUsuario)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "No puedes enviarte una solicitud a ti mismo"
                ));
            }

            if (!privadoPermitido(idActual, idUsuario)) {
                return ResponseEntity.status(403).body(Map.of(
                        "ok", false,
                        "mensaje", "El privado solo está permitido entre clientes o entre administración y especialistas"
                ));
            }

            if (relacionAceptada(idActual, idUsuario)) {
                return ResponseEntity.ok(Map.of(
                        "ok", true,
                        "estado", "ACEPTADA",
                        "mensaje", "Ya podéis hablar por privado"
                ));
            }

            List<Map<String, Object>> cruzada = jdbcTemplate.queryForList("""
                    SELECT id_solicitud AS idSolicitud, estado
                    FROM foro_solicitudes_privado
                    WHERE id_solicitante = ? AND id_destinatario = ?
                    """, idUsuario, idActual);

            if (!cruzada.isEmpty() && "PENDIENTE".equals(toStringOrEmpty(cruzada.get(0).get("estado")))) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Esta persona ya te ha enviado una solicitud. Revísala en la campana."
                ));
            }

            List<Map<String, Object>> existente = jdbcTemplate.queryForList("""
                    SELECT id_solicitud AS idSolicitud, estado
                    FROM foro_solicitudes_privado
                    WHERE id_solicitante = ? AND id_destinatario = ?
                    """, idActual, idUsuario);

            if (existente.isEmpty()) {
                jdbcTemplate.update("""
                        INSERT INTO foro_solicitudes_privado (id_solicitante, id_destinatario, estado)
                        VALUES (?, ?, 'PENDIENTE')
                        """, idActual, idUsuario);
            } else {
                String estado = toStringOrEmpty(existente.get(0).get("estado"));

                if ("RECHAZADA".equals(estado)) {
                    jdbcTemplate.update("""
                            UPDATE foro_solicitudes_privado
                            SET estado = 'PENDIENTE', fecha = CURRENT_TIMESTAMP, fecha_respuesta = NULL
                            WHERE id_solicitante = ? AND id_destinatario = ?
                            """, idActual, idUsuario);
                } else {
                    return ResponseEntity.ok(Map.of(
                            "ok", true,
                            "estado", estado,
                            "mensaje", mensajeEstado(estado)
                    ));
                }
            }

            messagingTemplate.convertAndSend("/topic/foro/notificacion/" + idUsuario, Map.of(
                    "tipo", "SOLICITUD_PRIVADO",
                    "deIdUsuario", idActual,
                    "deNombre", nombreVisible(actual),
                    "mensaje", "Quiere hablar contigo por privado",
                    "fecha", LocalDateTime.now().toString()
            ));

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "estado", "PENDIENTE",
                    "mensaje", "Solicitud enviada. Podréis hablar cuando la acepte."
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo enviar la solicitud: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/{idSolicitud}/aceptar")
    public ResponseEntity<?> aceptar(
            @PathVariable Long idSolicitud,
            Principal principal
    ) {
        return responder(idSolicitud, principal, "ACEPTADA");
    }

    @PutMapping("/{idSolicitud}/rechazar")
    public ResponseEntity<?> rechazar(
            @PathVariable Long idSolicitud,
            Principal principal
    ) {
        return responder(idSolicitud, principal, "RECHAZADA");
    }

    private ResponseEntity<?> responder(Long idSolicitud, Principal principal, String estado) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        }

        try {
            Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
            Integer idActual = toInteger(actual.get("idUsuario"));

            Map<String, Object> solicitud = jdbcTemplate.queryForMap("""
                    SELECT id_solicitud AS idSolicitud, id_solicitante AS idSolicitante, id_destinatario AS idDestinatario, estado
                    FROM foro_solicitudes_privado
                    WHERE id_solicitud = ?
                    """, idSolicitud);

            if (!Objects.equals(idActual, toInteger(solicitud.get("idDestinatario")))) {
                return ResponseEntity.status(403).body(Map.of(
                        "ok", false,
                        "mensaje", "Solo el destinatario puede responder la solicitud"
                ));
            }

            jdbcTemplate.update("""
                    UPDATE foro_solicitudes_privado
                    SET estado = ?, fecha_respuesta = CURRENT_TIMESTAMP
                    WHERE id_solicitud = ?
                    """, estado, idSolicitud);

            Integer idSolicitante = toInteger(solicitud.get("idSolicitante"));
            messagingTemplate.convertAndSend("/topic/foro/notificacion/" + idSolicitante, Map.of(
                    "tipo", "SOLICITUD_PRIVADO_" + estado,
                    "deIdUsuario", idActual,
                    "deNombre", nombreVisible(actual),
                    "mensaje", "ACEPTADA".equals(estado) ? "Ha aceptado tu solicitud de privado" : "Ha rechazado tu solicitud de privado",
                    "fecha", LocalDateTime.now().toString()
            ));

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "estado", estado,
                    "mensaje", "ACEPTADA".equals(estado) ? "Solicitud aceptada" : "Solicitud rechazada"
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo responder la solicitud: " + e.getMessage()
            ));
        }
    }


    private boolean privadoPermitido(Integer a, Integer b) {
        if (a == null || b == null) return false;
        boolean adminA = esAdmin(a);
        boolean adminB = esAdmin(b);
        if (adminA || adminB) {
            return (adminA && esEspecialista(b)) || (adminB && esEspecialista(a));
        }
        return true;
    }

    private boolean esAdmin(Integer idUsuario) {
        if (idUsuario == null) return false;
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM usuario_roles ur
                JOIN roles r ON r.id_rol = ur.id_rol
                WHERE ur.id_usuario = ?
                  AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                """, Integer.class, idUsuario);
        return total != null && total > 0;
    }

    private boolean esEspecialista(Integer idUsuario) {
        if (idUsuario == null) return false;
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM usuario_roles ur
                JOIN roles r ON r.id_rol = ur.id_rol
                WHERE ur.id_usuario = ?
                  AND (r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA')
                """, Integer.class, idUsuario);
        return total != null && total > 0;
    }

    private boolean relacionAceptada(Integer a, Integer b) {
        Long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM foro_solicitudes_privado
                WHERE estado = 'ACEPTADA'
                  AND (
                    (id_solicitante = ? AND id_destinatario = ?)
                    OR
                    (id_solicitante = ? AND id_destinatario = ?)
                  )
                """, Long.class, a, b, b, a);

        return total != null && total > 0;
    }

    private String mensajeEstado(String estado) {
        return switch (toStringOrEmpty(estado)) {
            case "PENDIENTE" -> "La solicitud está pendiente de respuesta.";
            case "ACEPTADA" -> "Ya podéis hablar por privado.";
            case "RECHAZADA" -> "La solicitud fue rechazada. Puedes volver a solicitarlo.";
            default -> "Solicitud registrada.";
        };
    }

    private Map<String, Object> normalizarSolicitud(Map<String, Object> raw) {
        Map<String, Object> m = new LinkedHashMap<>(raw);
        m.put("nombre", nombreSeguro(toStringOrEmpty(raw.get("nombre")), Boolean.TRUE.equals(toBoolean(raw.get("esAdmin"), false))));
        m.put("tipo", Boolean.TRUE.equals(toBoolean(raw.get("esAdmin"), false)) ? "Administrador" : "Cliente");
        return m;
    }

    private Map<String, Object> obtenerUsuarioPorEmail(String email) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    u.nombre,
                    u.email,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin
                FROM usuarios u
                WHERE u.email = ?
                """, email);

        if (usuarios.isEmpty()) {
            throw new RuntimeException("Usuario no encontrado");
        }

        return usuarios.get(0);
    }

    private Map<String, Object> obtenerUsuarioPorId(Integer idUsuario) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    u.nombre,
                    u.email,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin
                FROM usuarios u
                WHERE u.id_usuario = ?
                """, idUsuario);

        if (usuarios.isEmpty()) {
            throw new RuntimeException("Usuario no encontrado");
        }

        return usuarios.get(0);
    }

    private String nombreVisible(Map<String, Object> usuario) {
        if (usuario == null) return "Usuario";
        if (Boolean.TRUE.equals(toBoolean(usuario.get("esAdmin"), false))) return "Admin";
        return nombreSeguro(toStringOrEmpty(usuario.get("nombre")), false);
    }

    private String nombreSeguro(String nombre, boolean admin) {
        if (admin) return "Admin";
        String n = toStringOrEmpty(nombre).trim();
        if (n.isBlank() || n.contains("@")) return "Usuario";
        return n.length() > 60 ? n.substring(0, 60) : n;
    }

    private String toStringOrEmpty(Object valor) {
        return valor == null ? "" : valor.toString().trim();
    }

    private Integer toInteger(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Integer i) return i;
        if (valor instanceof Number n) return n.intValue();
        return Integer.parseInt(valor.toString());
    }

    private Boolean toBoolean(Object valor, boolean defecto) {
        if (valor == null) return defecto;
        if (valor instanceof Boolean b) return b;
        if (valor instanceof Number n) return n.intValue() != 0;
        String s = valor.toString().trim().toLowerCase(Locale.ROOT);
        if (s.equals("true") || s.equals("1") || s.equals("yes")) return true;
        if (s.equals("false") || s.equals("0") || s.equals("no")) return false;
        return defecto;
    }
}
