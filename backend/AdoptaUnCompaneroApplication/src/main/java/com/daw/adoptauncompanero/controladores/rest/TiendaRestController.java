package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import jakarta.annotation.PostConstruct;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.CrearPedidoRequest;
import com.daw.adoptauncompanero.dtos.PedidoDTO;
import com.daw.adoptauncompanero.servicio.interfaces.TiendaPedidoService;

@RestController
@RequestMapping("/api/tienda")
public class TiendaRestController {

    private static final List<String> PALABRAS_PROHIBIDAS = List.of(
            "puta", "puto", "mierda", "gilipollas", "imbecil", "imbécil",
            "idiota", "subnormal", "cabron", "cabrón", "zorra", "maricon",
            "maricón", "retrasado", "retrasada", "tonto", "tonta"
    );

    private final JdbcTemplate jdbcTemplate;
    private final TiendaPedidoService tiendaPedidoService;

    public TiendaRestController(
            JdbcTemplate jdbcTemplate,
            TiendaPedidoService tiendaPedidoService
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.tiendaPedidoService = tiendaPedidoService;
    }

    @PostConstruct
    public void prepararTablasStoreSocial() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS producto_comentarios (
                    id_comentario BIGINT AUTO_INCREMENT PRIMARY KEY,
                    id_producto BIGINT NOT NULL,
                    id_usuario INT NULL,
                    visitante_key VARCHAR(120) NULL,
                    autor_nombre VARCHAR(100) NOT NULL,
                    autor_avatar VARCHAR(600) NULL,
                    comentario VARCHAR(1200) NOT NULL,
                    respuesta_admin VARCHAR(1200) NULL,
                    fecha_respuesta_admin TIMESTAMP NULL,
                    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_producto_comentarios_producto (id_producto)
                )
                """);

        try { jdbcTemplate.execute("ALTER TABLE producto_comentarios ADD COLUMN respuesta_admin VARCHAR(1200) NULL"); } catch (Exception ignored) {}
        try { jdbcTemplate.execute("ALTER TABLE producto_comentarios ADD COLUMN fecha_respuesta_admin TIMESTAMP NULL"); } catch (Exception ignored) {}

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS producto_comentario_reacciones (
                    id_reaccion BIGINT AUTO_INCREMENT PRIMARY KEY,
                    id_comentario BIGINT NOT NULL,
                    actor_key VARCHAR(160) NOT NULL,
                    reaccion VARCHAR(12) NOT NULL,
                    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_producto_comentario_actor_reaccion (id_comentario, actor_key, reaccion),
                    INDEX idx_producto_reacciones_comentario (id_comentario)
                )
                """);

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS producto_valoraciones (
                    id_valoracion BIGINT AUTO_INCREMENT PRIMARY KEY,
                    id_producto BIGINT NOT NULL,
                    id_usuario INT NOT NULL,
                    estrellas INT NOT NULL,
                    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_producto_usuario_valoracion (id_producto, id_usuario),
                    INDEX idx_producto_valoraciones_producto (id_producto)
                )
                """);
    }

    @GetMapping("/productos")
    public ResponseEntity<List<Map<String, Object>>> productos() {
        List<Map<String, Object>> productos = jdbcTemplate.queryForList("""
                SELECT
                    p.id_producto AS idProducto,
                    p.nombre,
                    p.descripcion,
                    p.precio,
                    p.stock,
                    p.imagen,
                    p.imagenes,
                    p.especificaciones,
                    p.activo,
                    COALESCE((SELECT AVG(v.estrellas) FROM producto_valoraciones v WHERE v.id_producto = p.id_producto), 0) AS mediaEstrellas,
                    COALESCE((SELECT COUNT(*) FROM producto_valoraciones v WHERE v.id_producto = p.id_producto), 0) AS totalValoraciones
                FROM productos p
                WHERE p.activo = TRUE
                ORDER BY p.nombre ASC
                """);

        return ResponseEntity.ok(productos);
    }

    @GetMapping("/productos/{id}")
    public ResponseEntity<?> producto(@PathVariable Long id, Principal principal) {
        List<Map<String, Object>> productos = jdbcTemplate.queryForList("""
                SELECT
                    p.id_producto AS idProducto,
                    p.nombre,
                    p.descripcion,
                    p.precio,
                    p.stock,
                    p.imagen,
                    p.imagenes,
                    p.especificaciones,
                    p.activo,
                    COALESCE((SELECT AVG(v.estrellas) FROM producto_valoraciones v WHERE v.id_producto = p.id_producto), 0) AS mediaEstrellas,
                    COALESCE((SELECT COUNT(*) FROM producto_valoraciones v WHERE v.id_producto = p.id_producto), 0) AS totalValoraciones
                FROM productos p
                WHERE p.id_producto = ? AND p.activo = TRUE
                """, id);

        if (productos.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> producto = productos.get(0);
        producto.put("comentarios", comentariosProducto(id).getBody());
        producto.put("miValoracion", principal == null ? 0 : valoracionUsuario(id, principal.getName()));

        return ResponseEntity.ok(producto);
    }

    @GetMapping("/productos/{id}/comentarios")
    public ResponseEntity<List<Map<String, Object>>> comentariosProducto(@PathVariable Long id) {
        List<Map<String, Object>> comentarios = jdbcTemplate.queryForList("""
                SELECT
                    c.id_comentario AS idComentario,
                    c.id_producto AS idProducto,
                    c.autor_nombre AS autorNombre,
                    c.autor_avatar AS autorAvatar,
                    c.comentario,
                    c.respuesta_admin AS respuestaAdmin,
                    c.fecha_respuesta_admin AS fechaRespuestaAdmin,
                    c.fecha,
                    COALESCE(SUM(CASE WHEN r.reaccion = '👍' THEN 1 ELSE 0 END), 0) AS likes,
                    COALESCE(SUM(CASE WHEN r.reaccion = '❤️' THEN 1 ELSE 0 END), 0) AS corazones,
                    COALESCE(SUM(CASE WHEN r.reaccion = '😂' THEN 1 ELSE 0 END), 0) AS risas
                FROM producto_comentarios c
                LEFT JOIN producto_comentario_reacciones r ON r.id_comentario = c.id_comentario
                WHERE c.id_producto = ?
                GROUP BY c.id_comentario, c.id_producto, c.autor_nombre, c.autor_avatar, c.comentario, c.respuesta_admin, c.fecha_respuesta_admin, c.fecha
                ORDER BY c.fecha DESC, c.id_comentario DESC
                """, id);

        return ResponseEntity.ok(comentarios);
    }

    @PostMapping("/productos/{id}/comentarios")
    public ResponseEntity<?> comentar(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        String comentario = limpiarTexto(body.get("comentario"), 1200);
        if (comentario.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Escribe un comentario válido."));
        }

        String nombre;
        String avatar;
        Integer idUsuario = null;
        String visitanteKey = limpiarClave(body.get("visitanteKey"));

        if (principal != null) {
            Map<String, Object> usuario = usuarioActual(principal.getName());
            idUsuario = numero(usuario.get("idUsuario"));
            nombre = texto(usuario.get("nombrePublico"));
            if (nombre.isBlank()) nombre = texto(usuario.get("nombre"));
            avatar = texto(usuario.get("fotoPerfil"));
        } else {
            nombre = limpiarNombre(body.get("nombre"));
            avatar = limpiarAvatar(body.get("avatar"));
            if (nombre.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("mensaje", "Indica tu nombre para comentar."));
            }
        }

        jdbcTemplate.update("""
                INSERT INTO producto_comentarios
                (id_producto, id_usuario, visitante_key, autor_nombre, autor_avatar, comentario)
                VALUES (?, ?, ?, ?, ?, ?)
                """, id, idUsuario, visitanteKey.isBlank() ? null : visitanteKey, nombre, avatar, comentario);

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Comentario publicado."));
    }

    @PostMapping("/productos/comentarios/{idComentario}/reacciones")
    public ResponseEntity<?> reaccionarComentario(
            @PathVariable Long idComentario,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        String reaccion = texto(body.get("reaccion"));
        if (!List.of("👍", "❤️", "😂").contains(reaccion)) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Reacción no permitida."));
        }

        String actorKey;
        if (principal != null) {
            Map<String, Object> usuario = usuarioActual(principal.getName());
            actorKey = "U:" + numero(usuario.get("idUsuario"));
        } else {
            actorKey = "V:" + limpiarClave(body.get("visitanteKey"));
        }

        if (actorKey.endsWith(":")) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "No se pudo identificar la sesión."));
        }

        int existe = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM producto_comentario_reacciones
                WHERE id_comentario = ? AND actor_key = ? AND reaccion = ?
                """, Integer.class, idComentario, actorKey, reaccion);

        if (existe > 0) {
            jdbcTemplate.update("""
                    DELETE FROM producto_comentario_reacciones
                    WHERE id_comentario = ? AND actor_key = ? AND reaccion = ?
                    """, idComentario, actorKey, reaccion);
        } else {
            jdbcTemplate.update("""
                    INSERT INTO producto_comentario_reacciones (id_comentario, actor_key, reaccion)
                    VALUES (?, ?, ?)
                    """, idComentario, actorKey, reaccion);
        }

        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/productos/{id}/valoracion")
    public ResponseEntity<?> valorar(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("mensaje", "Inicia sesión para valorar con estrellas."));
        }

        int estrellas = numero(body.get("estrellas"));
        if (estrellas < 1 || estrellas > 5) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "La valoración debe ser de 1 a 5 estrellas."));
        }

        Map<String, Object> usuario = usuarioActual(principal.getName());
        int idUsuario = numero(usuario.get("idUsuario"));

        jdbcTemplate.update("""
                INSERT INTO producto_valoraciones (id_producto, id_usuario, estrellas)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE estrellas = VALUES(estrellas), fecha = CURRENT_TIMESTAMP
                """, id, idUsuario, estrellas);

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Valoración guardada."));
    }


    @GetMapping("/admin/comentarios")
    public ResponseEntity<?> comentariosAdmin(Principal principal) {
        if (!puedeAdministrar(principal)) {
            return ResponseEntity.status(principal == null ? 401 : 403)
                    .body(Map.of("mensaje", "No tienes permisos para gestionar comentarios."));
        }

        List<Map<String, Object>> comentarios = jdbcTemplate.queryForList("""
                SELECT
                    c.id_comentario AS idComentario,
                    c.id_producto AS idProducto,
                    p.nombre AS productoNombre,
                    COALESCE((SELECT AVG(v.estrellas) FROM producto_valoraciones v WHERE v.id_producto = c.id_producto), 0) AS mediaEstrellas,
                    COALESCE((SELECT COUNT(*) FROM producto_valoraciones v WHERE v.id_producto = c.id_producto), 0) AS totalValoraciones,
                    c.id_usuario AS idUsuario,
                    c.visitante_key AS visitanteKey,
                    c.autor_nombre AS autorNombre,
                    c.autor_avatar AS autorAvatar,
                    c.comentario,
                    c.respuesta_admin AS respuestaAdmin,
                    c.fecha_respuesta_admin AS fechaRespuestaAdmin,
                    c.fecha,
                    COALESCE(SUM(CASE WHEN r.reaccion = '👍' THEN 1 ELSE 0 END), 0) AS likes,
                    COALESCE(SUM(CASE WHEN r.reaccion = '❤️' THEN 1 ELSE 0 END), 0) AS corazones,
                    COALESCE(SUM(CASE WHEN r.reaccion = '😂' THEN 1 ELSE 0 END), 0) AS risas
                FROM producto_comentarios c
                LEFT JOIN productos p ON p.id_producto = c.id_producto
                LEFT JOIN producto_comentario_reacciones r ON r.id_comentario = c.id_comentario
                GROUP BY c.id_comentario, c.id_producto, p.nombre, c.id_usuario, c.visitante_key,
                         c.autor_nombre, c.autor_avatar, c.comentario, c.respuesta_admin, c.fecha_respuesta_admin, c.fecha
                ORDER BY c.fecha DESC, c.id_comentario DESC
                """);

        return ResponseEntity.ok(comentarios);
    }

    @PutMapping("/admin/comentarios/{idComentario}/respuesta")
    public ResponseEntity<?> responderComentarioAdmin(
            @PathVariable Long idComentario,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (!puedeAdministrar(principal)) {
            return ResponseEntity.status(principal == null ? 401 : 403)
                    .body(Map.of("mensaje", "No tienes permisos para responder comentarios."));
        }

        String respuesta = limpiarTexto(body.get("respuesta"), 1200);
        if (respuesta.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Escribe una respuesta válida."));
        }

        int actualizados = jdbcTemplate.update("""
                UPDATE producto_comentarios
                SET respuesta_admin = ?, fecha_respuesta_admin = CURRENT_TIMESTAMP
                WHERE id_comentario = ?
                """, respuesta, idComentario);

        if (actualizados <= 0) {
            return ResponseEntity.status(404).body(Map.of("mensaje", "Comentario no encontrado."));
        }

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Respuesta publicada."));
    }

    @DeleteMapping("/admin/comentarios/{idComentario}/respuesta")
    public ResponseEntity<?> eliminarRespuestaComentarioAdmin(@PathVariable Long idComentario, Principal principal) {
        if (!puedeAdministrar(principal)) {
            return ResponseEntity.status(principal == null ? 401 : 403)
                    .body(Map.of("mensaje", "No tienes permisos para eliminar respuestas."));
        }

        int actualizados = jdbcTemplate.update("""
                UPDATE producto_comentarios
                SET respuesta_admin = NULL, fecha_respuesta_admin = NULL
                WHERE id_comentario = ?
                """, idComentario);

        if (actualizados <= 0) {
            return ResponseEntity.status(404).body(Map.of("mensaje", "Comentario no encontrado."));
        }

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Respuesta eliminada."));
    }

    @DeleteMapping("/admin/comentarios/{idComentario}")
    public ResponseEntity<?> eliminarComentarioAdmin(@PathVariable Long idComentario, Principal principal) {
        if (!puedeAdministrar(principal)) {
            return ResponseEntity.status(principal == null ? 401 : 403)
                    .body(Map.of("mensaje", "No tienes permisos para eliminar comentarios."));
        }

        jdbcTemplate.update("DELETE FROM producto_comentario_reacciones WHERE id_comentario = ?", idComentario);
        int borrados = jdbcTemplate.update("DELETE FROM producto_comentarios WHERE id_comentario = ?", idComentario);

        if (borrados <= 0) {
            return ResponseEntity.status(404).body(Map.of("mensaje", "Comentario no encontrado."));
        }

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Comentario eliminado."));
    }

    @PostMapping("/pedidos")
    public ResponseEntity<?> crearPedido(
            @RequestBody CrearPedidoRequest request,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "Usuario no autenticado"
            ));
        }

        try {
            PedidoDTO pedido = tiendaPedidoService.crearPedido(
                    principal.getName(),
                    request
            );

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Pedido creado correctamente",
                    "pedido", pedido
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", e.getMessage()
            ));
        }
    }

    @GetMapping("/mis-pedidos")
    public ResponseEntity<?> misPedidos(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "Usuario no autenticado"
            ));
        }

        return ResponseEntity.ok(
                tiendaPedidoService.misPedidos(principal.getName())
        );
    }


    private boolean puedeAdministrar(Principal principal) {
        if (principal == null) return false;
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM usuarios u
                JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
                JOIN roles r ON r.id_rol = ur.id_rol
                WHERE u.email = ?
                  AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                """, Integer.class, principal.getName());
        return total != null && total > 0;
    }

    private Map<String, Object> usuarioActual(String email) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    u.nombre,
                    fp.nombre_publico AS nombrePublico,
                    fp.foto_perfil AS fotoPerfil
                FROM usuarios u
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                WHERE u.email = ?
                LIMIT 1
                """, email);

        return usuarios.isEmpty() ? Map.of() : usuarios.get(0);
    }

    private int valoracionUsuario(Long idProducto, String email) {
        Map<String, Object> usuario = usuarioActual(email);
        int idUsuario = numero(usuario.get("idUsuario"));
        if (idUsuario <= 0) return 0;

        Integer valor = jdbcTemplate.queryForObject("""
                SELECT COALESCE(MAX(estrellas), 0)
                FROM producto_valoraciones
                WHERE id_producto = ? AND id_usuario = ?
                """, Integer.class, idProducto, idUsuario);
        return valor == null ? 0 : valor;
    }

    private String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor).trim();
    }

    private Integer numero(Object valor) {
        if (valor == null) return 0;
        try {
            return Integer.parseInt(String.valueOf(valor));
        } catch (Exception e) {
            return 0;
        }
    }

    private String limpiarClave(Object valor) {
        return texto(valor).replaceAll("[^a-zA-Z0-9:_\\-]", "");
    }

    private String limpiarAvatar(Object valor) {
        String avatar = texto(valor);
        if (avatar.length() > 20 && !avatar.startsWith("/uploads") && !avatar.startsWith("http")) {
            return "🐾";
        }
        return avatar.isBlank() ? "🐾" : avatar;
    }

    private String limpiarNombre(Object valor) {
        String nombre = texto(valor).replaceAll("\\s+", " ");
        if (!nombre.matches("^[\\p{L} ]{2,60}$")) {
            return "";
        }
        return nombre;
    }

    private String limpiarTexto(Object valor, int max) {
        String texto = texto(valor)
                .replaceAll("[<>\\{\\}\\[\\]\\\\/=`\"']", "")
                .replaceAll("(?i)script|javascript:|onerror|onload", "")
                .replaceAll("[\\t\\x0B\\f\\r ]+", " ")
                .replaceAll("\\n{3,}", "\\n\\n")
                .trim();
        for (String palabra : PALABRAS_PROHIBIDAS) {
            texto = texto.replaceAll("(?iu)(?<![\\p{L}\\p{N}])" + Pattern.quote(palabra) + "(?![\\p{L}\\p{N}])", "****");
        }
        return texto.length() > max ? texto.substring(0, max) : texto;
    }
}
