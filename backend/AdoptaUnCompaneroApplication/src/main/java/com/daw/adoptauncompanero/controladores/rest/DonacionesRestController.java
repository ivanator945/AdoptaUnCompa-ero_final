package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.servicio.interfaces.EmailService;
import com.daw.adoptauncompanero.servicio.util.DonacionPdfGenerator;

import jakarta.annotation.PostConstruct;

@RestController
@RequestMapping("/api/donaciones")
@CrossOrigin(origins = "http://localhost:5173")
public class DonacionesRestController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private final JdbcTemplate jdbcTemplate;
    private final EmailService emailService;

    @Value("${app.donaciones.objetivo:1000}")
    private Double objetivoDonaciones;

    @Value("${app.donaciones.destacada.minimo:50}")
    private Double minimoDonacionDestacada;

    public DonacionesRestController(
            JdbcTemplate jdbcTemplate,
            EmailService emailService
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.emailService = emailService;
    }

    @PostConstruct
    public void asegurarColumnasVisitante() {
        ejecutarSqlIgnorandoError("ALTER TABLE donaciones ADD COLUMN nombre_visitante VARCHAR(190) NULL");
        ejecutarSqlIgnorandoError("ALTER TABLE donaciones ADD COLUMN email_visitante VARCHAR(190) NULL");
        ejecutarSqlIgnorandoError("ALTER TABLE donaciones ADD COLUMN estado VARCHAR(50) NULL");
        ejecutarSqlIgnorandoError("ALTER TABLE donaciones ADD COLUMN referencia_pago VARCHAR(100) NULL");
        ejecutarSqlIgnorandoError("ALTER TABLE donaciones MODIFY id_usuario INT NULL");
    }

    @GetMapping("/meta")
    public ResponseEntity<?> meta() {
        try {
            Double total = consultarTotalRecaudado();

            double objetivo = objetivoDonaciones == null || objetivoDonaciones <= 0
                    ? 1000.0
                    : objetivoDonaciones;

            double porcentaje = objetivo <= 0
                    ? 0.0
                    : Math.min(100.0, (total / objetivo) * 100.0);

            Long totalDonaciones = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM donaciones
                    WHERE estado IS NULL OR estado <> 'CANCELADA'
                    """, Long.class);

            return ResponseEntity.ok(respuesta()
                    .putValor("ok", true)
                    .putValor("total", total)
                    .putValor("totalRecaudado", total)
                    .putValor("objetivo", objetivo)
                    .putValor("porcentaje", porcentaje)
                    .putValor("totalDonaciones", totalDonaciones == null ? 0 : totalDonaciones)
            );

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.ok(respuesta()
                    .putValor("ok", true)
                    .putValor("total", 0.0)
                    .putValor("totalRecaudado", 0.0)
                    .putValor("objetivo", objetivoDonaciones == null ? 1000.0 : objetivoDonaciones)
                    .putValor("porcentaje", 0.0)
                    .putValor("totalDonaciones", 0)
            );
        }
    }

    /**
     * Endpoint publico y seguro.
     * Muestra donaciones grandes de forma anonima, sin nombre, email, referencia ni mensaje.
     */
    @GetMapping("/destacadas")
    public ResponseEntity<?> donacionesDestacadas(
            @RequestParam(defaultValue = "6") int limite
    ) {
        try {
            int limitSeguro = Math.max(1, Math.min(12, limite));
            double minimo = minimoDonacionDestacada == null || minimoDonacionDestacada <= 0
                    ? 50.0
                    : minimoDonacionDestacada;

            List<Map<String, Object>> destacadas = jdbcTemplate.queryForList("""
                    SELECT
                        d.id_donacion AS idDonacion,
                        d.cantidad,
                        d.fecha,
                        CASE
                            WHEN d.id_usuario IS NULL THEN 'Visitante solidario'
                            ELSE 'Cliente solidario'
                        END AS donante
                    FROM donaciones d
                    WHERE (d.estado IS NULL OR d.estado <> 'CANCELADA')
                      AND d.cantidad >= ?
                    ORDER BY d.cantidad DESC, d.fecha DESC, d.id_donacion DESC
                    LIMIT ?
                    """, minimo, limitSeguro);

            return ResponseEntity.ok(destacadas);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.ok(List.of());
        }
    }

    @PostMapping
    public ResponseEntity<?> crearDonacion(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        try {
            Double cantidad = toDouble(body.get("cantidad"));
            String mensaje = toStringOrEmpty(body.get("mensaje"));
            String metodoPago = toStringOrEmpty(body.get("metodoPago"));
            String nombreVisitante = toStringOrEmpty(body.get("nombreVisitante"));
            String emailVisitante = toStringOrEmpty(body.get("emailVisitante"));

            if (cantidad == null || cantidad <= 0) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "La cantidad debe ser mayor que 0"
                ));
            }

            if (cantidad > 10000) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "La cantidad maxima por donacion es de 10000 euros"
                ));
            }

            if (mensaje.length() > 1000) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El mensaje solidario no puede superar los 1000 caracteres"
                ));
            }

            boolean esCliente = principal != null;
            Integer idUsuario = null;
            String nombreDestino;
            String emailDestino;
            String tipoDonante;

            if (esCliente) {
                Map<String, Object> usuario = obtenerUsuario(principal.getName());

                idUsuario = toInteger(usuario.get("idUsuario"));
                nombreDestino = toStringOrEmpty(usuario.get("nombre"));
                emailDestino = toStringOrEmpty(usuario.get("email"));

                if (emailDestino.isBlank()) {
                    emailDestino = principal.getName();
                }

                tipoDonante = "CLIENTE";
            } else {
                if (nombreVisitante.isBlank()) {
                    nombreVisitante = "Donante solidario";
                }

                if (emailVisitante.isBlank()) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "ok", false,
                            "mensaje", "Para donar como visitante debes indicar un correo electronico"
                    ));
                }

                if (!EMAIL_PATTERN.matcher(emailVisitante).matches()) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "ok", false,
                            "mensaje", "El correo electronico del visitante no es valido"
                    ));
                }

                nombreDestino = nombreVisitante;
                emailDestino = emailVisitante.toLowerCase();
                tipoDonante = "VISITANTE";
            }

            if (metodoPago.isBlank()) {
                metodoPago = "DONACION_LOCAL";
            }

            String referenciaPago = "DON-" + System.currentTimeMillis();

            jdbcTemplate.update("""
                    INSERT INTO donaciones
                    (
                        cantidad,
                        mensaje,
                        estado,
                        metodo_pago,
                        referencia_pago,
                        id_usuario,
                        nombre_visitante,
                        email_visitante
                    )
                    VALUES (?, ?, 'COMPLETADA', ?, ?, ?, ?, ?)
                    """,
                    cantidad,
                    mensaje,
                    metodoPago,
                    referenciaPago,
                    idUsuario,
                    esCliente ? null : nombreDestino,
                    esCliente ? null : emailDestino
            );

            Long idDonacion = jdbcTemplate.queryForObject(
                    "SELECT LAST_INSERT_ID()",
                    Long.class
            );

            ResultadoEmail resultadoEmail = enviarJustificante(
                    idDonacion,
                    nombreDestino,
                    emailDestino,
                    cantidad,
                    metodoPago,
                    mensaje
            );

            Double total = consultarTotalRecaudado();

            return ResponseEntity.ok(respuesta()
                    .putValor("ok", true)
                    .putValor("mensaje", resultadoEmail.enviado()
                            ? "Donacion realizada correctamente. Te hemos enviado un justificante por correo."
                            : "Donacion realizada correctamente, pero Gmail no pudo enviar el justificante. Si registras una cuenta con ese mismo correo, podras verlo en Mis donaciones.")
                    .putValor("idDonacion", idDonacion == null ? 0 : idDonacion)
                    .putValor("cantidad", cantidad)
                    .putValor("referenciaPago", referenciaPago)
                    .putValor("totalRecaudado", total)
                    .putValor("objetivo", objetivoDonaciones == null ? 1000.0 : objetivoDonaciones)
                    .putValor("tipoDonante", tipoDonante)
                    .putValor("emailEnviado", resultadoEmail.enviado())
                    .putValor("errorEmail", resultadoEmail.error())
            );

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error creando donacion: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @PostMapping("/{idDonacion}/reenviar-justificante")
    public ResponseEntity<?> reenviarJustificante(
            @PathVariable Long idDonacion,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "Debes iniciar sesion para reenviar justificantes"
            ));
        }

        try {
            Map<String, Object> usuario = obtenerUsuario(principal.getName());
            String emailUsuario = toStringOrEmpty(usuario.get("email"));
            Integer idUsuarioPrincipal = toInteger(usuario.get("idUsuario"));

            Map<String, Object> donacion = obtenerDonacionCompleta(idDonacion);

            String emailDonacion = toStringOrEmpty(donacion.get("emailDestino"));
            String nombreDonante = toStringOrEmpty(donacion.get("nombreDonante"));
            Integer idUsuarioDonacion = toInteger(donacion.get("idUsuario"));

            boolean esPropiaPorUsuario = idUsuarioDonacion != null && idUsuarioPrincipal.equals(idUsuarioDonacion);
            boolean esPropiaPorEmailVisitante = idUsuarioDonacion == null && emailDonacion.equalsIgnoreCase(emailUsuario);

            if (!esPropiaPorUsuario && !esPropiaPorEmailVisitante) {
                return ResponseEntity.status(403).body(Map.of(
                        "ok", false,
                        "mensaje", "No puedes reenviar justificantes de otra cuenta"
                ));
            }

            Double cantidad = toDouble(donacion.get("cantidad"));
            String metodoPago = toStringOrEmpty(donacion.get("metodoPago"));
            String mensaje = toStringOrEmpty(donacion.get("mensaje"));

            ResultadoEmail resultadoEmail = enviarJustificante(
                    idDonacion,
                    nombreDonante,
                    emailDonacion,
                    cantidad,
                    metodoPago,
                    mensaje
            );

            if (!resultadoEmail.enviado()) {
                return ResponseEntity.status(500).body(respuesta()
                        .putValor("ok", false)
                        .putValor("mensaje", "No se pudo reenviar el justificante por Gmail")
                        .putValor("errorEmail", resultadoEmail.error())
                );
            }

            return ResponseEntity.ok(respuesta()
                    .putValor("ok", true)
                    .putValor("mensaje", "Justificante reenviado correctamente")
                    .putValor("emailEnviado", true)
            );

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.status(500).body(Map.of(
                    "ok", false,
                    "mensaje", "Error reenviando justificante: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @GetMapping("/mis-donaciones")
    public ResponseEntity<?> misDonaciones(
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "Usuario no autenticado"
            ));
        }

        try {
            Map<String, Object> usuario = obtenerUsuario(principal.getName());
            Integer idUsuario = toInteger(usuario.get("idUsuario"));
            String emailUsuario = toStringOrEmpty(usuario.get("email"));

            return ResponseEntity.ok(listarDonacionesPropias(idUsuario, emailUsuario));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando donaciones: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/mias")
    public ResponseEntity<?> misDonacionesAlias(
            Principal principal
    ) {
        return misDonaciones(principal);
    }

    /**
     * Deshabilitado por privacidad.
     * No se permite consultar donaciones privadas introduciendo un email en una ruta publica.
     */
    @GetMapping("/por-email")
    public ResponseEntity<?> donacionesPorEmailVisitante() {
        return ResponseEntity.status(403).body(Map.of(
                "ok", false,
                "mensaje", "Por seguridad, inicia sesion con ese correo para ver tus donaciones"
        ));
    }

    @GetMapping("/admin")
    public ResponseEntity<?> admin() {
        try {
            List<Map<String, Object>> donaciones = jdbcTemplate.queryForList("""
                    SELECT
                        d.id_donacion AS idDonacion,
                        d.cantidad,
                        d.mensaje,
                        d.fecha,
                        d.estado,
                        d.metodo_pago AS metodoPago,
                        d.referencia_pago AS referenciaPago,
                        d.id_usuario AS idUsuario,
                        d.nombre_visitante AS nombreVisitante,
                        d.email_visitante AS emailVisitante,
                        COALESCE(u.nombre, d.nombre_visitante, 'Visitante') AS nombreUsuario,
                        COALESCE(u.email, d.email_visitante) AS emailUsuario,
                        CASE WHEN d.id_usuario IS NULL THEN 'VISITANTE' ELSE 'CLIENTE' END AS tipoDonante
                    FROM donaciones d
                    LEFT JOIN usuarios u
                        ON u.id_usuario = d.id_usuario
                    ORDER BY d.fecha DESC, d.id_donacion DESC
                    """);

            return ResponseEntity.ok(donaciones);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando donaciones admin: " + e.getMessage()
            ));
        }
    }

    private List<Map<String, Object>> listarDonacionesPropias(Integer idUsuario, String emailUsuario) {
        return jdbcTemplate.queryForList("""
                SELECT
                    d.id_donacion AS idDonacion,
                    d.cantidad,
                    d.mensaje,
                    d.fecha,
                    d.estado,
                    d.metodo_pago AS metodoPago,
                    d.referencia_pago AS referenciaPago,
                    d.id_usuario AS idUsuario,
                    CASE WHEN d.id_usuario IS NULL THEN 'VISITANTE' ELSE 'CLIENTE' END AS tipoDonante
                FROM donaciones d
                WHERE d.id_usuario = ?
                   OR (
                        d.id_usuario IS NULL
                        AND LOWER(d.email_visitante) = LOWER(?)
                   )
                ORDER BY d.fecha DESC, d.id_donacion DESC
                """, idUsuario, emailUsuario);
    }

    private ResultadoEmail enviarJustificante(
            Long idDonacion,
            String nombreUsuario,
            String emailUsuario,
            Double cantidad,
            String metodoPago,
            String mensaje
    ) {
        try {
            if (emailUsuario == null || emailUsuario.isBlank()) {
                return new ResultadoEmail(false, "El donante no tiene email registrado");
            }

            byte[] pdf = DonacionPdfGenerator.generar(
                    idDonacion,
                    nombreUsuario,
                    emailUsuario,
                    cantidad,
                    metodoPago,
                    mensaje
            );

            emailService.enviarJustificanteDonacion(
                    emailUsuario,
                    nombreUsuario,
                    cantidad,
                    metodoPago,
                    mensaje,
                    pdf
            );

            return new ResultadoEmail(true, "");

        } catch (Exception e) {
            String error = obtenerMensajeCompleto(e);
            e.printStackTrace();
            return new ResultadoEmail(false, error);
        }
    }

    private Map<String, Object> obtenerDonacionCompleta(Long idDonacion) {
        List<Map<String, Object>> donaciones = jdbcTemplate.queryForList("""
                SELECT
                    d.id_donacion AS idDonacion,
                    d.cantidad,
                    d.mensaje,
                    d.fecha,
                    d.estado,
                    d.metodo_pago AS metodoPago,
                    d.referencia_pago AS referenciaPago,
                    d.id_usuario AS idUsuario,
                    COALESCE(u.nombre, d.nombre_visitante, 'Donante solidario') AS nombreDonante,
                    COALESCE(u.email, d.email_visitante) AS emailDestino
                FROM donaciones d
                LEFT JOIN usuarios u
                    ON u.id_usuario = d.id_usuario
                WHERE d.id_donacion = ?
                """, idDonacion);

        if (donaciones.isEmpty()) {
            throw new RuntimeException("Donacion no encontrada: " + idDonacion);
        }

        return donaciones.get(0);
    }

    private Double consultarTotalRecaudado() {
        Double total = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(cantidad), 0)
                FROM donaciones
                WHERE estado IS NULL OR estado <> 'CANCELADA'
                """, Double.class);

        return total == null ? 0.0 : total;
    }

    private Map<String, Object> obtenerUsuario(String email) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT
                    id_usuario AS idUsuario,
                    nombre,
                    email
                FROM usuarios
                WHERE email = ?
                """, email);

        if (usuarios.isEmpty()) {
            throw new RuntimeException("Usuario no encontrado: " + email);
        }

        return usuarios.get(0);
    }

    private Integer toInteger(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Integer) return (Integer) valor;
        if (valor instanceof Number) return ((Number) valor).intValue();
        return Integer.parseInt(valor.toString());
    }

    private Double toDouble(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Double) return (Double) valor;
        if (valor instanceof Number) return ((Number) valor).doubleValue();

        String texto = valor.toString().replace(",", ".").trim();

        if (texto.isEmpty()) return null;

        return Double.parseDouble(texto);
    }

    private String toStringOrEmpty(Object valor) {
        if (valor == null) return "";
        return valor.toString().trim();
    }

    private void ejecutarSqlIgnorandoError(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception ignored) {
            // La columna ya existe o la BBDD no permite ese ALTER. No rompemos el arranque.
        }
    }

    private String obtenerMensajeCompleto(Exception e) {
        StringBuilder sb = new StringBuilder();
        Throwable actual = e;

        while (actual != null) {
            if (actual.getMessage() != null && !actual.getMessage().isBlank()) {
                if (sb.length() > 0) {
                    sb.append(" | Causa: ");
                }

                sb.append(actual.getMessage());
            }

            actual = actual.getCause();
        }

        return sb.length() == 0 ? e.getClass().getSimpleName() : sb.toString();
    }

    private Respuesta respuesta() {
        return new Respuesta();
    }

    private static class Respuesta extends LinkedHashMap<String, Object> {
        Respuesta putValor(String key, Object value) {
            super.put(key, value);
            return this;
        }
    }

    private record ResultadoEmail(boolean enviado, String error) {
    }
}
