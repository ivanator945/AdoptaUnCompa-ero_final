package com.daw.adoptauncompanero.controladores.rest;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/estadisticas")
public class EstadisticasRestController {

    private final JdbcTemplate jdbcTemplate;

    public EstadisticasRestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard() {
        Map<String, Object> resp = new LinkedHashMap<>();

        resp.put("resumen", resumen());
        resp.put("solicitudesPorEstado", solicitudesPorEstado());
        resp.put("animalesPorEstado", animalesPorEstado());
        resp.put("donacionesPorMes", donacionesPorMes());
        resp.put("pedidosPorMes", pedidosPorMes());
        resp.put("productosBajoStock", productosBajoStock());
        resp.put("ultimasSolicitudes", ultimasSolicitudes());
        resp.put("ultimasDonaciones", ultimasDonaciones());

        // Métricas nuevas imprescindibles para el panel admin profesional.
        resp.put("usuariosPorRol", usuariosPorRol());
        resp.put("resumenComunidad", resumenComunidad());
        resp.put("resumenCitas", resumenCitas());
        resp.put("citasPorEstado", citasPorEstado());
        resp.put("ultimasCitas", ultimasCitas());
        resp.put("resumenOpiniones", resumenOpiniones());
        resp.put("comentariosRecientes", comentariosRecientes());

        return ResponseEntity.ok(resp);
    }

    private Map<String, Object> resumen() {
        Map<String, Object> r = new LinkedHashMap<>();

        r.put("usuarios", queryLong("SELECT COUNT(*) FROM usuarios"));
        r.put("animales", queryLong("SELECT COUNT(*) FROM animales"));
        r.put("animalesDisponibles", queryLong("""
                SELECT COUNT(*)
                FROM animales
                WHERE estado = 'DISPONIBLE'
                """));
        r.put("solicitudes", queryLong("SELECT COUNT(*) FROM solicitudes_adopcion"));
        r.put("solicitudesRevision", queryLong("""
                SELECT COUNT(*)
                FROM solicitudes_adopcion s
                JOIN estados_solicitud e ON e.id_estado = s.id_estado
                WHERE e.nombre = 'EN_REVISION'
                """));
        r.put("pedidos", queryLong("SELECT COUNT(*) FROM pedidos"));
        r.put("donaciones", queryLong("SELECT COUNT(*) FROM donaciones"));
        r.put("totalDonado", queryBigDecimal("""
                SELECT COALESCE(SUM(cantidad), 0)
                FROM donaciones
                """));
        r.put("totalPedidos", queryBigDecimal("""
                SELECT COALESCE(SUM(total), 0)
                FROM pedidos
                """));
        r.put("productosBajoStock", queryLong("""
                SELECT COUNT(*)
                FROM productos
                WHERE stock <= 5
                """));

        return r;
    }

    private List<Map<String, Object>> solicitudesPorEstado() {
        return queryList("""
                SELECT
                    e.nombre AS label,
                    COUNT(s.id_solicitud) AS total
                FROM estados_solicitud e
                LEFT JOIN solicitudes_adopcion s ON s.id_estado = e.id_estado
                GROUP BY e.id_estado, e.nombre
                ORDER BY total DESC
                """);
    }

    private List<Map<String, Object>> animalesPorEstado() {
        return queryList("""
                SELECT
                    estado AS label,
                    COUNT(*) AS total
                FROM animales
                GROUP BY estado
                ORDER BY total DESC
                """);
    }

    private List<Map<String, Object>> donacionesPorMes() {
        return queryList("""
                SELECT
                    DATE_FORMAT(fecha, '%Y-%m') AS label,
                    COUNT(*) AS totalDonaciones,
                    COALESCE(SUM(cantidad), 0) AS importe
                FROM donaciones
                WHERE fecha >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH)
                GROUP BY DATE_FORMAT(fecha, '%Y-%m')
                ORDER BY label ASC
                """);
    }

    private List<Map<String, Object>> pedidosPorMes() {
        return queryList("""
                SELECT
                    DATE_FORMAT(fecha, '%Y-%m') AS label,
                    COUNT(*) AS totalPedidos,
                    COALESCE(SUM(total), 0) AS importe
                FROM pedidos
                WHERE fecha >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH)
                GROUP BY DATE_FORMAT(fecha, '%Y-%m')
                ORDER BY label ASC
                """);
    }

    private List<Map<String, Object>> productosBajoStock() {
        return queryList("""
                SELECT
                    id_producto AS idProducto,
                    nombre,
                    stock,
                    precio
                FROM productos
                WHERE stock <= 5
                ORDER BY stock ASC, nombre ASC
                LIMIT 10
                """);
    }

    private List<Map<String, Object>> ultimasSolicitudes() {
        return queryList("""
                SELECT
                    s.id_solicitud AS idSolicitud,
                    s.fecha_solicitud AS fecha,
                    u.nombre AS usuario,
                    u.email AS email,
                    a.nombre AS animal,
                    e.nombre AS estado
                FROM solicitudes_adopcion s
                JOIN usuarios u ON u.id_usuario = s.id_usuario
                JOIN animales a ON a.id_animal = s.id_animal
                JOIN estados_solicitud e ON e.id_estado = s.id_estado
                ORDER BY s.fecha_solicitud DESC
                LIMIT 8
                """);
    }

    private List<Map<String, Object>> ultimasDonaciones() {
        return queryList("""
                SELECT
                    d.id_donacion AS idDonacion,
                    d.fecha,
                    d.cantidad,
                    d.metodo_pago AS metodoPago,
                    COALESCE(d.estado, 'COMPLETADA') AS estado,
                    u.nombre AS usuario,
                    u.email AS email
                FROM donaciones d
                JOIN usuarios u ON u.id_usuario = d.id_usuario
                ORDER BY d.fecha DESC
                LIMIT 8
                """);
    }


    private List<Map<String, Object>> usuariosPorRol() {
        return queryList("""
                SELECT
                    COALESCE(r.nombre, 'SIN_ROL') AS label,
                    COUNT(DISTINCT u.id_usuario) AS total
                FROM usuarios u
                LEFT JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
                LEFT JOIN roles r ON r.id_rol = ur.id_rol
                GROUP BY COALESCE(r.nombre, 'SIN_ROL')
                ORDER BY total DESC, label ASC
                """);
    }

    private Map<String, Object> resumenComunidad() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("mensajesGenerales", queryLong("""
                SELECT COUNT(*) FROM foro_mensajes
                WHERE sala = 'GENERAL' AND COALESCE(oculto, 0) = 0
                """));
        r.put("mensajesPrivados", queryLong("""
                SELECT COUNT(*) FROM foro_mensajes
                WHERE sala = 'PRIVADO' AND COALESCE(oculto, 0) = 0
                """));
        r.put("mensajesSoporte", queryLong("""
                SELECT COUNT(*) FROM foro_mensajes
                WHERE sala = 'SOPORTE' AND COALESCE(oculto, 0) = 0
                """));
        r.put("reportados", queryLong("""
                SELECT COUNT(*) FROM foro_mensajes
                WHERE COALESCE(reportado, 0) = 1 OR COALESCE(reportes, 0) > 0
                """));
        r.put("editados", queryLong("""
                SELECT COUNT(*) FROM foro_mensajes
                WHERE COALESCE(editado, 0) = 1
                """));
        r.put("visitantesActivos", queryLong("""
                SELECT COUNT(*) FROM foro_visitantes_activos
                WHERE fecha_actividad >= DATE_SUB(NOW(), INTERVAL 30 MINUTE)
                """));
        return r;
    }

    private Map<String, Object> resumenCitas() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("especialistasActivos", queryLong("""
                SELECT COUNT(*) FROM especialistas_cita
                WHERE COALESCE(activo, 1) = 1
                """));
        r.put("especialistasVisibles", queryLong("""
                SELECT COUNT(*) FROM especialistas_cita
                WHERE COALESCE(visible, 1) = 1
                """));
        r.put("bloqueosActivos", queryLong("""
                SELECT COUNT(*) FROM citas_especialista_bloqueos
                WHERE fin >= NOW()
                """));
        r.put("citasProgramadas", queryLong("""
                SELECT COUNT(*) FROM citas_adopcion
                WHERE tipo_cita = 'ESPECIALISTA'
                  AND COALESCE(estado, '') IN ('SOLICITADA', 'PROGRAMADA', 'CONFIRMADA')
                """));
        r.put("citasCanceladas24h", queryLong("""
                SELECT COUNT(*) FROM citas_adopcion
                WHERE COALESCE(estado, '') = 'CANCELADA'
                  AND fecha_cancelacion >= DATE_SUB(NOW(), INTERVAL 24 HOUR)
                """));
        return r;
    }

    private List<Map<String, Object>> citasPorEstado() {
        return queryList("""
                SELECT
                    COALESCE(estado, 'SIN_ESTADO') AS label,
                    COUNT(*) AS total
                FROM citas_adopcion
                WHERE tipo_cita = 'ESPECIALISTA'
                GROUP BY COALESCE(estado, 'SIN_ESTADO')
                ORDER BY total DESC, label ASC
                """);
    }

    private List<Map<String, Object>> ultimasCitas() {
        return queryList("""
                SELECT
                    c.id_cita AS idCita,
                    c.fecha_cita AS fecha,
                    c.estado AS estado,
                    COALESCE(u.nombre, 'Cliente') AS cliente,
                    COALESCE(u.email, '') AS email,
                    COALESCE(c.nombre_mascota, '') AS mascota,
                    COALESCE(c.motivo_consulta, '') AS motivo,
                    COALESCE(e.nombre, 'Especialista') AS especialista,
                    COALESCE(c.motivo_cancelacion, '') AS motivoCancelacion
                FROM citas_adopcion c
                LEFT JOIN usuarios u ON u.id_usuario = c.id_usuario_directo
                LEFT JOIN especialistas_cita e ON e.id_especialista = c.id_especialista
                WHERE c.tipo_cita = 'ESPECIALISTA'
                ORDER BY COALESCE(c.fecha_cancelacion, c.fecha_cita) DESC
                LIMIT 10
                """);
    }

    private Map<String, Object> resumenOpiniones() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("comentarios", queryLong("SELECT COUNT(*) FROM producto_comentarios"));
        r.put("respuestasAdmin", queryLong("""
                SELECT COUNT(*) FROM producto_comentarios
                WHERE respuesta_admin IS NOT NULL AND TRIM(respuesta_admin) <> ''
                """));
        r.put("reacciones", queryLong("SELECT COUNT(*) FROM producto_comentario_reacciones"));
        r.put("valoraciones", queryLong("SELECT COUNT(*) FROM producto_valoraciones"));
        r.put("mediaEstrellas", queryBigDecimal("""
                SELECT COALESCE(AVG(estrellas), 0) FROM producto_valoraciones
                """));
        return r;
    }

    private List<Map<String, Object>> comentariosRecientes() {
        return queryList("""
                SELECT
                    c.id_comentario AS idComentario,
                    c.fecha,
                    c.autor_nombre AS autor,
                    COALESCE(p.nombre, CONCAT('Producto #', c.id_producto)) AS producto,
                    c.comentario,
                    c.respuesta_admin AS respuestaAdmin
                FROM producto_comentarios c
                LEFT JOIN productos p ON p.id_producto = c.id_producto
                ORDER BY c.fecha DESC
                LIMIT 10
                """);
    }

    private Long queryLong(String sql) {
        try {
            Long value = jdbcTemplate.queryForObject(sql, Long.class);
            return value == null ? 0L : value;
        } catch (Exception e) {
            return 0L;
        }
    }

    private BigDecimal queryBigDecimal(String sql) {
        try {
            BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class);
            return value == null ? BigDecimal.ZERO : value;
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private List<Map<String, Object>> queryList(String sql) {
        try {
            return jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            return List.of();
        }
    }
}