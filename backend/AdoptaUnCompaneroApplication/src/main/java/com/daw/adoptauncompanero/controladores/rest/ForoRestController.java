package com.daw.adoptauncompanero.controladores.rest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/foro")
@CrossOrigin(origins = "http://localhost:5173")
public class ForoRestController {

    private final JdbcTemplate jdbcTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final int MAX_TEXTO = 1200;
    private static final int MAX_ALIAS = 40;
    private static final long MAX_FILE_SIZE = 8L * 1024L * 1024L;

    private static final List<String> PALABRAS_PROHIBIDAS = List.of(
            "puta", "puto", "mierda", "gilipollas", "imbecil", "imbécil",
            "idiota", "subnormal", "cabron", "cabrón", "zorra", "maricon",
            "maricón", "retrasado", "retrasada", "tonto", "tonta"
    );

    private static final List<String> NOMBRES_ARCHIVO_SOSPECHOSOS = List.of(
            "nude", "nudes", "porn", "porno", "xxx", "sex", "sexo", "desnudo", "desnuda", "nsfw"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "([a-zA-Z0-9._%+-]+)@([a-zA-Z0-9.-]+)\\.([a-zA-Z]{2,})"
    );

    private static final Pattern PATRONES_PELIGROSOS = Pattern.compile(
            "(<\\s*/?\\s*[a-zA-Z][^>]*>)|(<\\s*script)|(javascript\\s*:)|" +
                    "(data\\s*:\\s*text/html)|(on[a-zA-Z]+\\s*=)|(\\{\\{)|(%3c)|(%3e)|" +
                    "(\\b(eval|alert|prompt|confirm)\\s*\\()|" +
                    "(\\b(drop|truncate|alter)\\s+table\\b)|(\\bunion\\s+select\\b)|" +
                    "(\\bselect\\s+.+\\s+from\\b)|(--\\s)|(/\\*)|(\\*/)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL
    );

    public ForoRestController(
            JdbcTemplate jdbcTemplate,
            SimpMessagingTemplate messagingTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        crearTablaSiNoExiste();
    }

    private void crearTablaSiNoExiste() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS foro_mensajes (
                    id_mensaje BIGINT AUTO_INCREMENT PRIMARY KEY,
                    sala VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
                    id_usuario INT NULL,
                    usuario_nombre VARCHAR(190) NULL,
                    usuario_email VARCHAR(190) NULL,
                    alias_visitante VARCHAR(80) NULL,
                    visitante_key VARCHAR(120) NULL,
                    visitante_avatar VARCHAR(600) NULL,
                    id_destinatario INT NULL,
                    destinatario_nombre VARCHAR(190) NULL,
                    soporte_key VARCHAR(120) NULL,
                    mensaje TEXT NULL,
                    tipo VARCHAR(30) NOT NULL DEFAULT 'TEXTO',
                    adjunto_url VARCHAR(600) NULL,
                    adjunto_nombre VARCHAR(255) NULL,
                    encuesta_json TEXT NULL,
                    reacciones_json TEXT NULL,
                    editado BOOLEAN NOT NULL DEFAULT FALSE,
                    fecha_editado TIMESTAMP NULL,
                    editado_por VARCHAR(190) NULL,
                    oculto BOOLEAN NOT NULL DEFAULT FALSE,
                    reportado BOOLEAN NOT NULL DEFAULT FALSE,
                    reportes INT NOT NULL DEFAULT 0,
                    responde_a_id BIGINT NULL,
                    respuesta_autor VARCHAR(190) NULL,
                    respuesta_texto VARCHAR(255) NULL,
                    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_foro_sala_fecha (sala, fecha),
                    INDEX idx_foro_privado_origen (id_usuario),
                    INDEX idx_foro_privado_destino (id_destinatario),
                    INDEX idx_foro_soporte (soporte_key)
                )
                """);

        asegurarColumna("sala", "VARCHAR(30) NOT NULL DEFAULT 'GENERAL'");
        asegurarColumna("id_usuario", "INT NULL");
        asegurarColumna("usuario_nombre", "VARCHAR(190) NULL");
        asegurarColumna("usuario_email", "VARCHAR(190) NULL");
        asegurarColumna("alias_visitante", "VARCHAR(80) NULL");
        asegurarColumna("visitante_key", "VARCHAR(120) NULL");
        asegurarColumna("visitante_avatar", "VARCHAR(600) NULL");
        asegurarColumna("id_destinatario", "INT NULL");
        asegurarColumna("destinatario_nombre", "VARCHAR(190) NULL");
        asegurarColumna("soporte_key", "VARCHAR(120) NULL");
        asegurarColumna("mensaje", "TEXT NULL");
        asegurarColumna("tipo", "VARCHAR(30) NOT NULL DEFAULT 'TEXTO'");
        asegurarColumna("adjunto_url", "VARCHAR(600) NULL");
        asegurarColumna("adjunto_nombre", "VARCHAR(255) NULL");
        asegurarColumna("encuesta_json", "TEXT NULL");
        asegurarColumna("reacciones_json", "TEXT NULL");
        asegurarColumna("soporte_etiqueta", "VARCHAR(80) NULL");
        asegurarColumna("soporte_estado", "VARCHAR(20) NOT NULL DEFAULT 'ABIERTO'");
        asegurarColumna("editado", "BOOLEAN NOT NULL DEFAULT FALSE");
        asegurarColumna("fecha_editado", "TIMESTAMP NULL");
        asegurarColumna("editado_por", "VARCHAR(190) NULL");
        asegurarColumna("oculto", "BOOLEAN NOT NULL DEFAULT FALSE");
        asegurarColumna("reportado", "BOOLEAN NOT NULL DEFAULT FALSE");
        asegurarColumna("reportes", "INT NOT NULL DEFAULT 0");
        asegurarColumna("responde_a_id", "BIGINT NULL");
        asegurarColumna("respuesta_autor", "VARCHAR(190) NULL");
        asegurarColumna("respuesta_texto", "VARCHAR(255) NULL");

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS foro_bloqueos (
                    id_bloqueo BIGINT AUTO_INCREMENT PRIMARY KEY,
                    id_bloqueador INT NOT NULL,
                    id_bloqueado INT NOT NULL,
                    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_foro_bloqueo (id_bloqueador, id_bloqueado),
                    INDEX idx_foro_bloqueador (id_bloqueador),
                    INDEX idx_foro_bloqueado (id_bloqueado)
                )
                """);

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS foro_perfiles (
                    id_usuario INT PRIMARY KEY,
                    nombre_publico VARCHAR(80) NULL,
                    foto_perfil VARCHAR(600) NULL,
                    biografia VARCHAR(255) NULL,
                    actualizado TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                )
                """);

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS foro_visitantes_activos (
                    visitante_key VARCHAR(120) PRIMARY KEY,
                    alias_normalizado VARCHAR(80) NOT NULL,
                    alias_visible VARCHAR(80) NOT NULL,
                    avatar VARCHAR(600) NULL,
                    fecha_actividad TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    INDEX idx_foro_visitante_alias (alias_normalizado),
                    INDEX idx_foro_visitante_fecha (fecha_actividad)
                )
                """);

        asegurarColumna("fecha", "TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP");
        crearTablaSolicitudesPrivadoSiNoExiste();
    }

    private void crearTablaSolicitudesPrivadoSiNoExiste() {
        try {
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
        } catch (Exception ignored) {
        }
    }

    private void asegurarColumna(String columna, String definicion) {
        try {
            jdbcTemplate.execute("ALTER TABLE foro_mensajes ADD COLUMN " + columna + " " + definicion);
        } catch (Exception ignored) {
        }
    }

    @GetMapping("/general")
    public ResponseEntity<?> listarGeneral(@RequestParam(defaultValue = "80") int limite) {
        crearTablaSiNoExiste();
        int safeLimit = Math.min(Math.max(limite, 10), 200);

        List<Map<String, Object>> mensajes = jdbcTemplate.queryForList("""
                SELECT
                    id_mensaje AS idMensaje,
                    sala,
                    id_usuario AS idUsuario,
                    COALESCE(usuario_nombre, alias_visitante, 'Visitante') AS autor,
                    alias_visitante AS aliasVisitante,
                    visitante_key AS visitanteKey,
                    visitante_avatar AS fotoPerfil,
                    id_destinatario AS idDestinatario,
                    destinatario_nombre AS destinatario,
                    soporte_key AS soporteKey,
                    soporte_etiqueta AS soporteEtiqueta,
                    soporte_estado AS estado,
                    mensaje,
                    tipo,
                    adjunto_url AS adjuntoUrl,
                    adjunto_nombre AS adjuntoNombre,
                    encuesta_json AS encuestaJson,
                    reacciones_json AS reaccionesJson,
                    editado,
                    fecha_editado AS fechaEditado,
                    editado_por AS editadoPor,
                    reportado,
                    responde_a_id AS respondeAId,
                    respuesta_autor AS respuestaAutor,
                    respuesta_texto AS respuestaTexto,
                    fecha
                FROM foro_mensajes
                WHERE sala = 'GENERAL'
                  AND oculto = FALSE
                ORDER BY fecha DESC
                LIMIT ?
                """, safeLimit);

        Collections.reverse(mensajes);
        return ResponseEntity.ok(mensajes.stream().map(this::normalizarMensaje).toList());
    }

    @PostMapping("/general")
    public ResponseEntity<?> enviarGeneral(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        try {
            Map<String, Object> usuario = principal == null ? null : obtenerUsuarioPorEmail(principal.getName());
            String alias = usuario == null ? limpiarAlias(toStringOrEmpty(body.get("alias"))) : nombreVisible(usuario);
            String visitanteKey = limpiarVisitanteKey(toStringOrEmpty(body.get("visitanteKey")));
            String visitanteAvatar = limpiarAvatarVisitante(toStringOrEmpty(body.get("visitanteAvatar")));

            if (alias.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Debes indicar un nombre para participar en la comunidad"));
            }
            if (usuario == null && !nombreVisitanteValido(alias)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre de visitante solo puede contener letras y espacios. No uses números, código ni caracteres especiales."));
            }
            if (contienePalabraProhibida(alias)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre contiene palabras no permitidas"));
            }

            if (usuario == null) {
                if (visitanteKey.isBlank()) {
                    return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo identificar tu sesión de visitante. Recarga la página."));
                }
                if (!aliasDisponibleParaVisitante(alias, visitanteKey)) {
                    return ResponseEntity.status(409).body(Map.of("ok", false, "mensaje", "Ese nombre ya está siendo usado por otro visitante. Elige otro."));
                }
                registrarVisitanteActivo(alias, visitanteKey, visitanteAvatar);
            }

            String tipo = normalizarTipo(toStringOrEmpty(body.get("tipo")));
            String mensajeOriginal = toStringOrEmpty(body.get("mensaje"));
            String errorProfesional = validarContenidoProfesional(usuario, "mensaje", mensajeOriginal);
            if (errorProfesional != null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", errorProfesional));
            }
            String mensaje = esUsuarioProfesional(usuario) ? recortar(mensajeOriginal, MAX_TEXTO).trim() : sanitizarMensaje(mensajeOriginal);
            String adjuntoUrl = limpiarUrl(toStringOrEmpty(body.get("adjuntoUrl")));
            String adjuntoNombre = recortar(toStringOrEmpty(body.get("adjuntoNombre")), 255);
            if (esPdfAdjunto(adjuntoUrl, adjuntoNombre)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Por seguridad no se permite subir PDF en el chat general."));
            }
            String encuestaJson = construirEncuestaJson(body.get("encuesta"));

            if (!tipo.equals("ENCUESTA") && mensaje.isBlank() && adjuntoUrl.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El mensaje no puede estar vacío"));
            }
            if (tipo.equals("ENCUESTA") && encuestaJson == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La encuesta debe tener una pregunta y al menos dos opciones"));
            }

            Map<String, Object> respuesta = construirRespuestaMeta(body);

            jdbcTemplate.update("""
                    INSERT INTO foro_mensajes
                    (sala, id_usuario, usuario_nombre, usuario_email, alias_visitante, visitante_key, visitante_avatar, mensaje, tipo, adjunto_url, adjunto_nombre, encuesta_json, responde_a_id, respuesta_autor, respuesta_texto)
                    VALUES ('GENERAL', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    usuario == null ? null : toInteger(usuario.get("idUsuario")),
                    usuario == null ? null : nombreVisible(usuario),
                    usuario == null ? null : toStringOrEmpty(usuario.get("email")),
                    usuario == null ? alias : null,
                    usuario == null ? visitanteKey : null,
                    usuario == null ? blankToNull(visitanteAvatar) : null,
                    mensaje,
                    tipo,
                    adjuntoUrl.isBlank() ? null : adjuntoUrl,
                    adjuntoNombre.isBlank() ? null : adjuntoNombre,
                    encuestaJson,
                    respuesta.get("id"),
                    respuesta.get("autor"),
                    respuesta.get("texto")
            );

            Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            Map<String, Object> creado = obtenerMensaje(id);
            messagingTemplate.convertAndSend("/topic/foro/general", creado);
            return ResponseEntity.ok(creado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo enviar el mensaje: " + e.getMessage()));
        }
    }


    @PostMapping("/visitantes/validar")
    public ResponseEntity<?> validarVisitante(@RequestBody Map<String, Object> body) {
        crearTablaSiNoExiste();
        String alias = limpiarAlias(toStringOrEmpty(body.get("alias")));
        String visitanteKey = limpiarVisitanteKey(toStringOrEmpty(body.get("visitanteKey")));
        String avatar = limpiarAvatarVisitante(toStringOrEmpty(body.get("visitanteAvatar")));

        if (alias.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Elige un nombre para participar como visitante"));
        }
        if (pareceEmail(alias)) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Usa un nombre, no un correo electrónico"));
        }
        if (!nombreVisitanteValido(alias)) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre solo puede contener letras y espacios. No uses números, código ni caracteres especiales."));
        }
        if (contienePalabraProhibida(alias)) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Ese nombre no está permitido"));
        }
        if (visitanteKey.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo identificar tu sesión. Recarga la página."));
        }
        if (!aliasDisponibleParaVisitante(alias, visitanteKey)) {
            return ResponseEntity.status(409).body(Map.of("ok", false, "mensaje", "Ese nombre ya está siendo usado por otro visitante. Elige otro."));
        }
        registrarVisitanteActivo(alias, visitanteKey, avatar);
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "alias", alias,
                "visitanteKey", visitanteKey,
                "visitanteAvatar", avatar
        ));
    }

    @PostMapping("/upload")
    public ResponseEntity<?> subirArchivo(@RequestParam("archivo") MultipartFile archivo, @RequestParam(value = "sala", required = false) String sala) {
        try {
            if (archivo == null || archivo.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Debes seleccionar un archivo"));
            }
            if (archivo.getSize() > MAX_FILE_SIZE) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El archivo no puede superar 8MB"));
            }

            String original = Optional.ofNullable(archivo.getOriginalFilename()).orElse("archivo");
            if (nombreArchivoSospechoso(original)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El archivo no supera la revisión de seguridad"));
            }

            String extension = "";
            int idx = original.lastIndexOf('.');
            if (idx >= 0) extension = original.substring(idx).toLowerCase(Locale.ROOT);

            if ("GENERAL".equalsIgnoreCase(toStringOrEmpty(sala)) && ".pdf".equals(extension)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Por seguridad no se permite subir PDF en el chat general"));
            }

            List<String> permitidas = List.of(".jpg", ".jpeg", ".png", ".webp", ".gif", ".pdf", ".doc", ".docx", ".txt");
            if (!permitidas.contains(extension)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Formato no permitido. Usa imágenes, GIF, PDF o documentos"));
            }

            String contentType = Optional.ofNullable(archivo.getContentType()).orElse("").toLowerCase(Locale.ROOT);
            boolean imagen = List.of(".jpg", ".jpeg", ".png", ".webp", ".gif").contains(extension);
            if (imagen && !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El archivo indicado no parece una imagen válida"));
            }

            Path carpeta = Paths.get(uploadDir, "foro").toAbsolutePath().normalize();
            Files.createDirectories(carpeta);
            String nombreSeguro = "foro-" + UUID.randomUUID() + extension;
            Path destino = carpeta.resolve(nombreSeguro).normalize();
            archivo.transferTo(destino.toFile());

            String tipoArchivo = extension.equals(".gif") ? "GIF" : (imagen ? "IMAGEN" : "ARCHIVO");
            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "url", "http://localhost:8080/uploads/foro/" + nombreSeguro,
                    "nombre", original,
                    "tipo", tipoArchivo
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error subiendo archivo: " + e.getMessage()));
        }
    }

    @PutMapping("/mensajes/{id}/reportar")
    public ResponseEntity<?> reportar(@PathVariable Long id) {
        jdbcTemplate.update("""
                UPDATE foro_mensajes
                SET reportado = TRUE, reportes = reportes + 1
                WHERE id_mensaje = ?
                """, id);
        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Mensaje reportado correctamente"));
    }

    @PostMapping("/mensajes/{id}/votar")
    public ResponseEntity<?> votarEncuesta(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        try {
            Integer opcion = toInteger(body.get("opcion"));
            if (opcion == null || opcion < 0) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Opción no válida"));
            }

            Map<String, Object> msg = jdbcTemplate.queryForMap("SELECT encuesta_json FROM foro_mensajes WHERE id_mensaje = ?", id);
            String raw = toStringOrEmpty(msg.get("encuesta_json"));
            if (raw.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Este mensaje no tiene encuesta"));
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> encuesta = objectMapper.readValue(raw, Map.class);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> opciones = (List<Map<String, Object>>) encuesta.get("opciones");
            if (opcion >= opciones.size()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Opción no válida"));
            }

            Map<String, Object> elegida = new LinkedHashMap<>(opciones.get(opcion));
            Integer votos = toInteger(elegida.get("votos"));
            elegida.put("votos", votos == null ? 1 : votos + 1);
            opciones.set(opcion, elegida);
            encuesta.put("opciones", opciones);

            String nuevoJson = objectMapper.writeValueAsString(encuesta);
            jdbcTemplate.update("UPDATE foro_mensajes SET encuesta_json = ? WHERE id_mensaje = ?", nuevoJson, id);
            Map<String, Object> actualizado = obtenerMensaje(id);
            messagingTemplate.convertAndSend("/topic/foro/general", Map.of("tipoEvento", "ENCUESTA_ACTUALIZADA", "mensaje", actualizado));
            return ResponseEntity.ok(actualizado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo votar: " + e.getMessage()));
        }
    }

    @PostMapping("/mensajes/{id}/reaccion")
    public ResponseEntity<?> reaccionarMensaje(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Principal principal,
            HttpServletRequest request
    ) {
        try {
            String reaccion = normalizarReaccion(toStringOrEmpty(body.get("reaccion")));
            if (reaccion.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Reacción no válida"));
            }

            String actor = actorReaccion(principal, body, request);
            if (actor.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica tu nombre para reaccionar"));
            }

            Map<String, Object> msg = jdbcTemplate.queryForMap("SELECT reacciones_json FROM foro_mensajes WHERE id_mensaje = ?", id);
            Map<String, String> porActor = leerReaccionesPorActor(toStringOrEmpty(msg.get("reacciones_json")));

            String actual = porActor.get(actor);
            if (reaccion.equals(actual)) {
                porActor.remove(actor);
            } else {
                porActor.put(actor, reaccion);
            }

            String nuevoJson = objectMapper.writeValueAsString(Map.of("version", 2, "usuarios", porActor));
            jdbcTemplate.update("UPDATE foro_mensajes SET reacciones_json = ? WHERE id_mensaje = ?", nuevoJson, id);

            Map<String, Object> actualizado = obtenerMensaje(id);
            emitirActualizacionMensaje(actualizado, "REACCION_ACTUALIZADA");
            return ResponseEntity.ok(actualizado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo guardar la reacción: " + e.getMessage()));
        }
    }

    @PutMapping("/mensajes/{id}")
    public ResponseEntity<?> editarMensaje(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        try {
            Map<String, Object> mensaje = mensajeRaw(id);
            if (!puedeGestionarMensaje(mensaje, principal, body)) {
                return ResponseEntity.status(403).body(Map.of("ok", false, "mensaje", "No puedes editar este mensaje"));
            }

            Map<String, Object> editor = principal == null ? null : obtenerUsuarioPorEmail(principal.getName());
            String nuevoTextoOriginal = toStringOrEmpty(body.get("mensaje"));
            String errorProfesional = validarContenidoProfesional(editor, "mensaje", nuevoTextoOriginal);
            if (errorProfesional != null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", errorProfesional));
            }
            String nuevoTexto = esUsuarioProfesional(editor) ? recortar(nuevoTextoOriginal, MAX_TEXTO).trim() : sanitizarMensaje(nuevoTextoOriginal);
            if (nuevoTexto.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El mensaje no puede quedar vacío"));
            }

            String editorVisible = editorVisible(principal, body);
            jdbcTemplate.update("""
                    UPDATE foro_mensajes
                    SET mensaje = ?, editado = TRUE, fecha_editado = CURRENT_TIMESTAMP, editado_por = ?
                    WHERE id_mensaje = ?
                    """, nuevoTexto, editorVisible, id);

            Map<String, Object> actualizado = obtenerMensaje(id);
            emitirActualizacionMensaje(actualizado, "MENSAJE_EDITADO");
            return ResponseEntity.ok(actualizado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo editar: " + e.getMessage()));
        }
    }

    @DeleteMapping("/mensajes/{id}")
    public ResponseEntity<?> eliminarMensaje(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            Principal principal
    ) {
        try {
            Map<String, Object> payload = body == null ? Map.of() : body;
            Map<String, Object> mensaje = mensajeRaw(id);
            if (!puedeGestionarMensaje(mensaje, principal, payload)) {
                return ResponseEntity.status(403).body(Map.of("ok", false, "mensaje", "No puedes eliminar este mensaje"));
            }

            jdbcTemplate.update("UPDATE foro_mensajes SET oculto = TRUE WHERE id_mensaje = ?", id);
            Map<String, Object> actualizado = normalizarMensaje(mensajeRaw(id));
            emitirActualizacionMensaje(actualizado, "MENSAJE_ELIMINADO");
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Mensaje eliminado"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo eliminar: " + e.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Principal principal) {
        if (principal == null) return ResponseEntity.ok(Map.of("autenticado", false));
        Map<String, Object> usuario = obtenerUsuarioPorEmail(principal.getName());
        return ResponseEntity.ok(Map.of(
                "autenticado", true,
                "idUsuario", usuario.get("idUsuario"),
                "nombre", nombreVisible(usuario),
                "nombrePublico", nombreVisible(usuario),
                "fotoPerfil", toStringOrEmpty(usuario.get("fotoPerfil")),
                "biografia", toStringOrEmpty(usuario.get("biografia")),
                "esAdmin", Boolean.TRUE.equals(toBoolean(usuario.get("esAdmin"), false)),
                "esEspecialista", esEspecialista(toInteger(usuario.get("idUsuario")))
        ));
    }

    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        try {
            Map<String, Object> usuario = obtenerUsuarioPorEmail(principal.getName());
            Integer idUsuario = toInteger(usuario.get("idUsuario"));

            String nombrePublico = limpiarAlias(toStringOrEmpty(body.get("nombrePublico")));
            String fotoPerfil = limpiarFotoPerfilComunidad(toStringOrEmpty(body.get("fotoPerfil")));
            String biografia = sanitizarMensaje(toStringOrEmpty(body.get("biografia")));

            if (!nombrePublico.isBlank() && contienePalabraProhibida(nombrePublico)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre público contiene palabras no permitidas"));
            }

            jdbcTemplate.update("""
                    INSERT INTO foro_perfiles (id_usuario, nombre_publico, foto_perfil, biografia)
                    VALUES (?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                        nombre_publico = VALUES(nombre_publico),
                        foto_perfil = VALUES(foto_perfil),
                        biografia = VALUES(biografia)
                    """,
                    idUsuario,
                    nombrePublico.isBlank() ? null : nombrePublico,
                    fotoPerfil.isBlank() ? null : fotoPerfil,
                    biografia.isBlank() ? null : recortar(biografia, 255)
            );

            Map<String, Object> actualizado = obtenerUsuarioPorEmail(principal.getName());
            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "idUsuario", idUsuario,
                    "nombrePublico", nombreVisible(actualizado),
                    "fotoPerfil", toStringOrEmpty(actualizado.get("fotoPerfil")),
                    "biografia", toStringOrEmpty(actualizado.get("biografia"))
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo actualizar el perfil: " + e.getMessage()));
        }
    }

    @GetMapping("/usuarios")
    public ResponseEntity<?> usuarios(Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Debes iniciar sesión"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));
        boolean actualEsAdmin = esAdmin(idActual);
        boolean actualEsEspecialista = esEspecialista(idActual);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    COALESCE(fp.nombre_publico, u.nombre) AS nombre,
                    u.email,
                    fp.foto_perfil AS fotoPerfil,
                    fp.biografia AS biografia,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA')
                    ) AS esEspecialista,
                    ec.tipo AS tipoEspecialista,
                    ec.especialidad AS especialidad,
                    EXISTS(
                        SELECT 1 FROM foro_bloqueos b
                        WHERE b.id_bloqueador = ? AND b.id_bloqueado = u.id_usuario
                    ) AS bloqueadoPorMi,
                    EXISTS(
                        SELECT 1 FROM foro_bloqueos b
                        WHERE b.id_bloqueador = u.id_usuario AND b.id_bloqueado = ?
                    ) AS meBloqueo
                FROM usuarios u
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                LEFT JOIN especialistas_cita ec ON ec.id_usuario = u.id_usuario
                WHERE u.id_usuario <> ?
                ORDER BY u.nombre ASC
                """, idActual, idActual, idActual);

        List<Map<String, Object>> usuarios = new ArrayList<>();
        for (Map<String, Object> u : rows) {
            Integer idOtro = toInteger(u.get("idUsuario"));
            boolean admin = Boolean.TRUE.equals(toBoolean(u.get("esAdmin"), false));
            boolean especialista = Boolean.TRUE.equals(toBoolean(u.get("esEspecialista"), false));

            // Flujo profesional de privados:
            // - Admin: solo veterinarios/especialistas.
            // - Veterinarios/especialistas: solo administración/Soporte Patitas.
            // - Clientes: no se mezclan con los privados profesionales.
            if (actualEsAdmin && !especialista) continue;
            if (actualEsEspecialista && !admin) continue;
            if (!actualEsAdmin && !actualEsEspecialista && (admin || especialista)) continue;

            String tipoEspecialista = toStringOrEmpty(u.get("tipoEspecialista"));
            String especialidad = toStringOrEmpty(u.get("especialidad"));
            String tipoVisible = admin ? "Soporte" : (especialista ? (tipoEspecialista.equalsIgnoreCase("VETERINARIO") ? "Veterinario" : "Especialista") : "Cliente");
            if (especialista && !especialidad.isBlank()) tipoVisible += " · " + recortar(especialidad, 60);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idUsuario", idOtro);
            item.put("nombre", admin ? "Soporte Patitas" : nombreVisible(u));
            item.put("nombrePublico", admin ? "Soporte Patitas" : nombreVisible(u));
            item.put("tipo", tipoVisible);
            item.put("esSoporte", admin);
            item.put("esAdmin", admin);
            item.put("esEspecialista", especialista);
            item.put("fotoPerfil", toStringOrEmpty(u.get("fotoPerfil")));
            item.put("biografia", toStringOrEmpty(u.get("biografia")));
            item.put("bloqueadoPorMi", Boolean.TRUE.equals(toBoolean(u.get("bloqueadoPorMi"), false)));
            item.put("meBloqueo", Boolean.TRUE.equals(toBoolean(u.get("meBloqueo"), false)));
            item.put("estadoSolicitud", (admin && actualEsEspecialista) || (especialista && actualEsAdmin) ? "ACEPTADA" : estadoRelacionPrivada(idActual, idOtro));
            usuarios.add(item);
        }
        return ResponseEntity.ok(usuarios);
    }

    @GetMapping("/privado/conversaciones")
    public ResponseEntity<?> conversaciones(Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        List<Map<String, Object>> conversaciones = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    u.nombre,
                    MAX(f.fecha) AS ultimaFecha,
                    COUNT(*) AS total,
                    SUBSTRING_INDEX(GROUP_CONCAT(f.id_mensaje ORDER BY f.fecha DESC, f.id_mensaje DESC), ',', 1) AS ultimoIdMensaje,
                    SUBSTRING_INDEX(GROUP_CONCAT(COALESCE(f.id_usuario, 0) ORDER BY f.fecha DESC, f.id_mensaje DESC), ',', 1) AS ultimoIdUsuario,
                    SUBSTRING_INDEX(GROUP_CONCAT(COALESCE(f.usuario_nombre, '') ORDER BY f.fecha DESC, f.id_mensaje DESC), ',', 1) AS ultimoAutor,
                    SUBSTRING_INDEX(GROUP_CONCAT(COALESCE(f.mensaje, '') ORDER BY f.fecha DESC, f.id_mensaje DESC SEPARATOR '|||'), '|||', 1) AS ultimoMensaje,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA')
                    ) AS esEspecialista
                FROM foro_mensajes f
                JOIN usuarios u
                  ON u.id_usuario = CASE WHEN f.id_usuario = ? THEN f.id_destinatario ELSE f.id_usuario END
                WHERE f.sala = 'PRIVADO'
                  AND (f.id_usuario = ? OR f.id_destinatario = ?)
                  AND f.oculto = FALSE
                GROUP BY u.id_usuario, u.nombre
                ORDER BY ultimaFecha DESC
                """, idActual, idActual, idActual);

        boolean actualEsAdmin = esAdmin(idActual);
        boolean actualEsEspecialista = esEspecialista(idActual);

        return ResponseEntity.ok(conversaciones.stream()
                .filter(c -> {
                    boolean admin = Boolean.TRUE.equals(toBoolean(c.get("esAdmin"), false));
                    boolean especialista = Boolean.TRUE.equals(toBoolean(c.get("esEspecialista"), false));
                    if (actualEsAdmin) return especialista;
                    if (actualEsEspecialista) return admin;
                    return !admin && !especialista;
                })
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    boolean admin = Boolean.TRUE.equals(toBoolean(c.get("esAdmin"), false));
                    boolean especialista = Boolean.TRUE.equals(toBoolean(c.get("esEspecialista"), false));
                    m.put("idUsuario", c.get("idUsuario"));
                    m.put("nombre", admin ? "Soporte Patitas" : nombreVisible(c));
                    m.put("tipo", admin ? "Soporte" : (especialista ? "Especialista/Veterinario" : "Cliente"));
                    m.put("esAdmin", admin);
                    m.put("esSoporte", admin);
                    m.put("esEspecialista", especialista);
                    m.put("ultimaFecha", c.get("ultimaFecha"));
                    m.put("total", c.get("total"));
                    m.put("ultimoIdMensaje", c.get("ultimoIdMensaje"));
                    m.put("ultimoIdUsuario", c.get("ultimoIdUsuario"));
                    m.put("ultimoAutor", c.get("ultimoAutor"));
                    m.put("ultimoMensaje", c.get("ultimoMensaje"));
                    return m;
                }).toList());
    }


    @GetMapping("/privado/bloqueados")
    public ResponseEntity<?> bloqueados(Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    COALESCE(fp.nombre_publico, u.nombre) AS nombre,
                    fp.foto_perfil AS fotoPerfil,
                    b.fecha
                FROM foro_bloqueos b
                JOIN usuarios u ON u.id_usuario = b.id_bloqueado
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                WHERE b.id_bloqueador = ?
                ORDER BY b.fecha DESC
                """, idActual);

        return ResponseEntity.ok(rows.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idUsuario", r.get("idUsuario"));
            m.put("nombre", nombreSeguroPublico(toStringOrEmpty(r.get("nombre"))));
            m.put("fotoPerfil", toStringOrEmpty(r.get("fotoPerfil")));
            m.put("fecha", r.get("fecha"));
            return m;
        }).toList());
    }

    @PostMapping("/privado/bloquear/{idUsuario}")
    public ResponseEntity<?> bloquearUsuario(@PathVariable Integer idUsuario, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        if (Objects.equals(idActual, idUsuario)) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No puedes bloquearte a ti mismo"));
        }

        jdbcTemplate.update("""
                INSERT IGNORE INTO foro_bloqueos (id_bloqueador, id_bloqueado)
                VALUES (?, ?)
                """, idActual, idUsuario);

        jdbcTemplate.update("""
                UPDATE foro_solicitudes_privado
                SET estado = 'BLOQUEADA', fecha_respuesta = CURRENT_TIMESTAMP
                WHERE (id_solicitante = ? AND id_destinatario = ?)
                   OR (id_solicitante = ? AND id_destinatario = ?)
                """, idActual, idUsuario, idUsuario, idActual);

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Usuario bloqueado"));
    }

    @DeleteMapping("/privado/bloquear/{idUsuario}")
    public ResponseEntity<?> desbloquearUsuario(@PathVariable Integer idUsuario, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        jdbcTemplate.update("DELETE FROM foro_bloqueos WHERE id_bloqueador = ? AND id_bloqueado = ?", idActual, idUsuario);

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Usuario desbloqueado"));
    }

    @DeleteMapping("/privado/conversacion/{idUsuario}")
    public ResponseEntity<?> eliminarConversacionPrivada(@PathVariable Integer idUsuario, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        jdbcTemplate.update("""
                UPDATE foro_mensajes
                SET oculto = TRUE
                WHERE sala = 'PRIVADO'
                  AND ((id_usuario = ? AND id_destinatario = ?) OR (id_usuario = ? AND id_destinatario = ?))
                """, idActual, idUsuario, idUsuario, idActual);

        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Conversación eliminada"));
    }

    @GetMapping("/privado/{idUsuario}")
    public ResponseEntity<?> listarPrivado(@PathVariable Integer idUsuario, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
        Integer idActual = toInteger(actual.get("idUsuario"));

        if (relacionBloqueada(idActual, idUsuario)) {
            return ResponseEntity.status(403).body(Map.of("ok", false, "bloqueado", true, "mensaje", "No se puede abrir esta conversación porque existe un bloqueo"));
        }
        if (!privadoPermitido(idActual, idUsuario)) {
            return ResponseEntity.status(403).body(Map.of("ok", false, "mensaje", "El privado solo está permitido entre clientes o entre administración y especialistas"));
        }
        if (!relacionPrivadaAceptada(idActual, idUsuario)) {
            return ResponseEntity.status(403).body(Map.of("ok", false, "requiereSolicitud", true, "mensaje", "Para ver esta conversación primero debe aceptarse una solicitud de privado"));
        }

        List<Map<String, Object>> mensajes = jdbcTemplate.queryForList("""
                SELECT
                    f.id_mensaje AS idMensaje,
                    f.sala,
                    f.id_usuario AS idUsuario,
                    f.usuario_nombre AS autor,
                    fp.foto_perfil AS fotoPerfil,
                    f.id_destinatario AS idDestinatario,
                    f.destinatario_nombre AS destinatario,
                    f.mensaje,
                    f.tipo,
                    f.adjunto_url AS adjuntoUrl,
                    f.adjunto_nombre AS adjuntoNombre,
                    f.encuesta_json AS encuestaJson,
                    f.reacciones_json AS reaccionesJson,
                    f.editado,
                    f.fecha_editado AS fechaEditado,
                    f.editado_por AS editadoPor,
                    f.reportado,
                    f.responde_a_id AS respondeAId,
                    f.respuesta_autor AS respuestaAutor,
                    f.respuesta_texto AS respuestaTexto,
                    f.fecha
                FROM foro_mensajes f
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = f.id_usuario
                WHERE f.sala = 'PRIVADO'
                  AND f.oculto = FALSE
                  AND ((f.id_usuario = ? AND f.id_destinatario = ?) OR (f.id_usuario = ? AND f.id_destinatario = ?))
                ORDER BY f.fecha ASC
                """, idActual, idUsuario, idUsuario, idActual);

        return ResponseEntity.ok(mensajes.stream().map(this::normalizarMensaje).toList());
    }

    @PostMapping("/privado/{idUsuario}")
    public ResponseEntity<?> enviarPrivado(@PathVariable Integer idUsuario, @RequestBody Map<String, Object> body, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Debes iniciar sesión para enviar privados"));
        try {
            Map<String, Object> actual = obtenerUsuarioPorEmail(principal.getName());
            Map<String, Object> destinatario = obtenerUsuarioPorId(idUsuario);
            Integer idActual = toInteger(actual.get("idUsuario"));

            if (Objects.equals(idActual, idUsuario)) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No puedes enviarte un privado a ti mismo"));
            if (relacionBloqueada(idActual, idUsuario)) {
                return ResponseEntity.status(403).body(Map.of("ok", false, "bloqueado", true, "mensaje", "No se puede enviar: existe un bloqueo en esta conversación"));
            }
            if (!privadoPermitido(idActual, idUsuario)) {
                return ResponseEntity.status(403).body(Map.of("ok", false, "mensaje", "El privado solo está permitido entre clientes o entre administración y especialistas"));
            }
            if (!relacionPrivadaAceptada(idActual, idUsuario)) {
                return ResponseEntity.status(403).body(Map.of("ok", false, "requiereSolicitud", true, "mensaje", "Antes de enviar mensajes privados esta persona debe aceptar tu solicitud"));
            }

            String mensajeOriginal = toStringOrEmpty(body.get("mensaje"));
            String errorProfesional = validarContenidoProfesional(actual, "mensaje", mensajeOriginal);
            if (errorProfesional != null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", errorProfesional));
            }
            String mensaje = esUsuarioProfesional(actual) ? recortar(mensajeOriginal, MAX_TEXTO).trim() : sanitizarMensaje(mensajeOriginal);
            String etiqueta = normalizarEtiquetaSoporte(toStringOrEmpty(body.get("etiqueta")));
            String tipo = normalizarTipo(toStringOrEmpty(body.get("tipo")));
            String adjuntoUrl = limpiarUrl(toStringOrEmpty(body.get("adjuntoUrl")));
            String adjuntoNombre = recortar(toStringOrEmpty(body.get("adjuntoNombre")), 255);
            if (mensaje.isBlank() && adjuntoUrl.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El mensaje no puede estar vacío"));
            }

            Map<String, Object> respuesta = construirRespuestaMeta(body);

            jdbcTemplate.update("""
                    INSERT INTO foro_mensajes
                    (sala, id_usuario, usuario_nombre, usuario_email, id_destinatario, destinatario_nombre, mensaje, tipo, adjunto_url, adjunto_nombre, responde_a_id, respuesta_autor, respuesta_texto)
                    VALUES ('PRIVADO', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, idActual, nombreVisible(actual), actual.get("email"), idUsuario, nombreVisible(destinatario), mensaje, tipo, blankToNull(adjuntoUrl), blankToNull(adjuntoNombre), respuesta.get("id"), respuesta.get("autor"), respuesta.get("texto"));

            Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            Map<String, Object> creado = obtenerMensaje(id);
            messagingTemplate.convertAndSend("/topic/foro/privado/" + idUsuario, creado);
            messagingTemplate.convertAndSend("/topic/foro/privado/" + idActual, creado);
            messagingTemplate.convertAndSend("/topic/foro/notificacion/" + idUsuario, Map.of(
                    "tipo", "PRIVADO",
                    "deIdUsuario", idActual,
                    "deNombre", nombreVisible(actual),
                    "mensaje", mensaje.isBlank() ? "Te ha enviado un archivo" : mensaje,
                    "fecha", LocalDateTime.now().toString()
            ));
            return ResponseEntity.ok(creado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo enviar el privado: " + e.getMessage()));
        }
    }

    @GetMapping("/soporte")
    public ResponseEntity<?> listarSoporte(
            @RequestParam(required = false) String alias,
            @RequestParam(required = false) String visitanteKey,
            Principal principal
    ) {
        try {
            String key = soporteKey(principal, alias, visitanteKey);
            if (key.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica un nombre para contactar con soporte"));
            }
            List<Map<String, Object>> mensajes = jdbcTemplate.queryForList("""
                    SELECT
                        id_mensaje AS idMensaje,
                        sala,
                        id_usuario AS idUsuario,
                        usuario_nombre AS autor,
                        alias_visitante AS aliasVisitante,
                        visitante_key AS visitanteKey,
                        visitante_avatar AS fotoPerfil,
                        id_destinatario AS idDestinatario,
                        destinatario_nombre AS destinatario,
                        soporte_key AS soporteKey,
                        soporte_etiqueta AS soporteEtiqueta,
                        mensaje,
                        tipo,
                        adjunto_url AS adjuntoUrl,
                        adjunto_nombre AS adjuntoNombre,
                        reacciones_json AS reaccionesJson,
                        editado,
                        fecha_editado AS fechaEditado,
                        editado_por AS editadoPor,
                        reportado,
                        reportes,
                        responde_a_id AS respondeAId,
                        respuesta_autor AS respuestaAutor,
                        respuesta_texto AS respuestaTexto,
                        fecha
                    FROM foro_mensajes
                    WHERE sala = 'SOPORTE'
                      AND soporte_key = ?
                      AND oculto = FALSE
                    ORDER BY fecha ASC
                    """, key);
            return ResponseEntity.ok(mensajes.stream().map(this::normalizarMensaje).toList());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo cargar soporte: " + e.getMessage()));
        }
    }

    @PostMapping("/soporte")
    public ResponseEntity<?> enviarSoporte(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        try {
            Map<String, Object> usuario = principal == null ? null : obtenerUsuarioPorEmail(principal.getName());
            String alias = usuario == null ? limpiarAlias(toStringOrEmpty(body.get("alias"))) : nombreVisible(usuario);
            String visitanteKey = limpiarVisitanteKey(toStringOrEmpty(body.get("visitanteKey")));
            String visitanteAvatar = limpiarAvatarVisitante(toStringOrEmpty(body.get("visitanteAvatar")));
            String key = soporteKey(principal, alias, visitanteKey);
            if (key.isBlank() || alias.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica un nombre para hablar con soporte"));
            }
            if (usuario == null) {
                if (visitanteKey.isBlank()) {
                    return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo identificar tu sesión de visitante. Recarga la página."));
                }
                if (!aliasDisponibleParaVisitante(alias, visitanteKey)) {
                    return ResponseEntity.status(409).body(Map.of("ok", false, "mensaje", "Ese nombre ya está siendo usado por otro visitante. Elige otro."));
                }
                registrarVisitanteActivo(alias, visitanteKey, visitanteAvatar);
            }

            String mensajeOriginal = toStringOrEmpty(body.get("mensaje"));
            String errorProfesional = validarContenidoProfesional(usuario, "mensaje", mensajeOriginal);
            if (errorProfesional != null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", errorProfesional));
            }
            String mensaje = esUsuarioProfesional(usuario) ? recortar(mensajeOriginal, MAX_TEXTO).trim() : sanitizarMensaje(mensajeOriginal);
            String etiqueta = normalizarEtiquetaSoporte(toStringOrEmpty(body.get("etiqueta")));
            String tipo = normalizarTipo(toStringOrEmpty(body.get("tipo")));
            String adjuntoUrl = limpiarUrl(toStringOrEmpty(body.get("adjuntoUrl")));
            String adjuntoNombre = recortar(toStringOrEmpty(body.get("adjuntoNombre")), 255);
            if (mensaje.isBlank() && adjuntoUrl.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El mensaje no puede estar vacío"));
            }

            Map<String, Object> respuesta = construirRespuestaMeta(body);

            jdbcTemplate.update("""
                    INSERT INTO foro_mensajes
                    (sala, id_usuario, usuario_nombre, usuario_email, alias_visitante, visitante_key, visitante_avatar, id_destinatario, destinatario_nombre, soporte_key, soporte_etiqueta, mensaje, tipo, adjunto_url, adjunto_nombre, responde_a_id, respuesta_autor, respuesta_texto)
                    VALUES ('SOPORTE', ?, ?, ?, ?, ?, ?, ?, 'Soporte Patitas', ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    usuario == null ? null : toInteger(usuario.get("idUsuario")),
                    usuario == null ? null : nombreVisible(usuario),
                    usuario == null ? null : toStringOrEmpty(usuario.get("email")),
                    usuario == null ? alias : null,
                    usuario == null ? visitanteKey : null,
                    usuario == null ? blankToNull(visitanteAvatar) : null,
                    obtenerIdPrimerAdmin(),
                    key,
                    etiqueta,
                    mensaje,
                    tipo,
                    blankToNull(adjuntoUrl),
                    blankToNull(adjuntoNombre),
                    respuesta.get("id"),
                    respuesta.get("autor"),
                    respuesta.get("texto")
            );
            Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            Map<String, Object> creado = obtenerMensaje(id);
            messagingTemplate.convertAndSend("/topic/foro/soporte/" + key, creado);
            messagingTemplate.convertAndSend("/topic/foro/admin/soporte", creado);
            return ResponseEntity.ok(creado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo enviar a soporte: " + e.getMessage()));
        }
    }

    @GetMapping("/admin/soporte/conversaciones")
    public ResponseEntity<?> adminSoporteConversaciones() {
        crearTablaSiNoExiste();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    soporte_key AS soporteKey,
                    COALESCE(MAX(CASE WHEN usuario_nombre IS NOT NULL AND usuario_nombre <> 'Soporte Patitas' THEN usuario_nombre END), MAX(alias_visitante), soporte_key) AS nombre,
                    MAX(fecha) AS ultimaFecha,
                    MAX(soporte_etiqueta) AS etiqueta,
                    COALESCE(MAX(soporte_estado), 'ABIERTO') AS estado,
                    COUNT(*) AS total,
                    SUM(CASE WHEN reportado = TRUE THEN 1 ELSE 0 END) AS reportados,
                    SUBSTRING_INDEX(GROUP_CONCAT(id_mensaje ORDER BY fecha DESC, id_mensaje DESC), ',', 1) AS ultimoIdMensaje,
                    SUBSTRING_INDEX(GROUP_CONCAT(COALESCE(id_usuario, 0) ORDER BY fecha DESC, id_mensaje DESC), ',', 1) AS ultimoIdUsuario,
                    SUBSTRING_INDEX(GROUP_CONCAT(COALESCE(usuario_nombre, alias_visitante, '') ORDER BY fecha DESC, id_mensaje DESC), ',', 1) AS ultimoAutor,
                    SUBSTRING_INDEX(GROUP_CONCAT(COALESCE(mensaje, '') ORDER BY fecha DESC, id_mensaje DESC SEPARATOR '|||'), '|||', 1) AS ultimoMensaje
                FROM foro_mensajes
                WHERE sala = 'SOPORTE'
                GROUP BY soporte_key
                ORDER BY ultimaFecha DESC
                """);
        return ResponseEntity.ok(rows);
    }

    @GetMapping("/admin/soporte/{key}")
    public ResponseEntity<?> adminSoporteMensajes(@PathVariable String key) {
        crearTablaSiNoExiste();
        List<Map<String, Object>> mensajes = jdbcTemplate.queryForList("""
                SELECT
                    id_mensaje AS idMensaje,
                    sala,
                    id_usuario AS idUsuario,
                    usuario_nombre AS autor,
                    alias_visitante AS aliasVisitante,
                    visitante_key AS visitanteKey,
                    visitante_avatar AS fotoPerfil,
                    id_destinatario AS idDestinatario,
                    destinatario_nombre AS destinatario,
                    soporte_key AS soporteKey,
                    soporte_etiqueta AS soporteEtiqueta,
                    soporte_estado AS estado,
                    mensaje,
                    tipo,
                    adjunto_url AS adjuntoUrl,
                    adjunto_nombre AS adjuntoNombre,
                    reacciones_json AS reaccionesJson,
                    editado,
                    fecha_editado AS fechaEditado,
                    editado_por AS editadoPor,
                    responde_a_id AS respondeAId,
                    respuesta_autor AS respuestaAutor,
                    respuesta_texto AS respuestaTexto,
                    fecha
                FROM foro_mensajes
                WHERE sala = 'SOPORTE'
                  AND soporte_key = ?
                  AND oculto = FALSE
                ORDER BY fecha ASC
                """, key);
        return ResponseEntity.ok(mensajes.stream().map(this::normalizarMensaje).toList());
    }

    @PostMapping("/admin/soporte/{key}/responder")
    public ResponseEntity<?> adminResponderSoporte(
            @PathVariable String key,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        try {
            crearTablaSiNoExiste();
            Map<String, Object> admin = obtenerUsuarioPorEmail(principal.getName());
            String mensajeOriginal = toStringOrEmpty(body.get("mensaje"));
            String errorProfesional = validarContenidoProfesional(admin, "mensaje", mensajeOriginal);
            if (errorProfesional != null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", errorProfesional));
            }
            String mensaje = recortar(mensajeOriginal, MAX_TEXTO).trim();
            String tipo = normalizarTipo(toStringOrEmpty(body.get("tipo")));
            String adjuntoUrl = limpiarUrl(toStringOrEmpty(body.get("adjuntoUrl")));
            String adjuntoNombre = recortar(toStringOrEmpty(body.get("adjuntoNombre")), 255);
            if (mensaje.isBlank() && adjuntoUrl.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El mensaje no puede estar vacío"));
            }

            Map<String, Object> respuesta = construirRespuestaMeta(body);

            Integer destinatario = null;
            if (key.startsWith("U:")) {
                destinatario = Integer.parseInt(key.substring(2));
            }
            String aliasVisitante = key.startsWith("V:") ? key.substring(2) : null;

            jdbcTemplate.update("""
                    INSERT INTO foro_mensajes
                    (sala, id_usuario, usuario_nombre, usuario_email, alias_visitante, id_destinatario, destinatario_nombre, soporte_key, soporte_etiqueta, mensaje, tipo, adjunto_url, adjunto_nombre, responde_a_id, respuesta_autor, respuesta_texto)
                    VALUES ('SOPORTE', ?, 'Soporte Patitas', ?, ?, ?, ?, ?, 'Respuesta', ?, ?, ?, ?, ?, ?, ?)
                    """,
                    toInteger(admin.get("idUsuario")),
                    admin.get("email"),
                    aliasVisitante,
                    destinatario,
                    aliasVisitante == null ? "Cliente" : aliasVisitante,
                    key,
                    mensaje,
                    tipo,
                    blankToNull(adjuntoUrl),
                    blankToNull(adjuntoNombre),
                    respuesta.get("id"),
                    respuesta.get("autor"),
                    respuesta.get("texto")
            );
            Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            Map<String, Object> creado = obtenerMensaje(id);
            messagingTemplate.convertAndSend("/topic/foro/soporte/" + key, creado);
            if (destinatario != null) {
                messagingTemplate.convertAndSend("/topic/foro/notificacion/" + destinatario, Map.of(
                        "tipo", "SOPORTE",
                        "deNombre", "Soporte Patitas",
                        "mensaje", mensaje.isBlank() ? "Soporte te ha enviado un archivo" : mensaje,
                        "fecha", LocalDateTime.now().toString()
                ));
            }
            return ResponseEntity.ok(creado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo responder soporte: " + e.getMessage()));
        }
    }

    @PutMapping("/admin/soporte/{key}/estado")
    public ResponseEntity<?> adminCambiarEstadoSoporte(
            @PathVariable String key,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        try {
            crearTablaSiNoExiste();
            String estado = toStringOrEmpty(body.get("estado")).trim().toUpperCase(Locale.ROOT);
            if (!List.of("ABIERTO", "CONCLUIDO").contains(estado)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Estado de ticket no válido"));
            }

            int actualizados = jdbcTemplate.update("""
                    UPDATE foro_mensajes
                    SET soporte_estado = ?
                    WHERE sala = 'SOPORTE'
                      AND soporte_key = ?
                    """, estado, key);

            if (actualizados == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Ticket de soporte no encontrado"));
            }

            messagingTemplate.convertAndSend("/topic/foro/admin/soporte", Map.of(
                    "tipoEvento", "SOPORTE_ESTADO",
                    "soporteKey", key,
                    "estado", estado
            ));

            return ResponseEntity.ok(Map.of("ok", true, "soporteKey", key, "estado", estado));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo cambiar el estado del ticket: " + e.getMessage()));
        }
    }

    @DeleteMapping("/admin/soporte/{key}")
    public ResponseEntity<?> adminEliminarTicketSoporte(
            @PathVariable String key,
            Principal principal
    ) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("mensaje", "No autorizado"));
        try {
            int eliminados = jdbcTemplate.update("""
                    DELETE FROM foro_mensajes
                    WHERE sala = 'SOPORTE'
                      AND soporte_key = ?
                    """, key);

            if (eliminados == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Ticket de soporte no encontrado"));
            }

            messagingTemplate.convertAndSend("/topic/foro/admin/soporte", Map.of(
                    "tipoEvento", "SOPORTE_ELIMINADO",
                    "soporteKey", key
            ));

            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Ticket eliminado"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo eliminar el ticket: " + e.getMessage()));
        }
    }

    @GetMapping("/admin/mensajes")
    public ResponseEntity<?> adminMensajes(
            @RequestParam(required = false) String sala,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean ocultos,
            @RequestParam(required = false) Boolean reportados
    ) {
        crearTablaSiNoExiste();
        StringBuilder sql = new StringBuilder("""
                SELECT
                    id_mensaje AS idMensaje,
                    sala,
                    id_usuario AS idUsuario,
                    usuario_nombre AS autor,
                    usuario_email AS emailUsuario,
                    alias_visitante AS aliasVisitante,
                    visitante_key AS visitanteKey,
                    visitante_avatar AS fotoPerfil,
                    id_destinatario AS idDestinatario,
                    destinatario_nombre AS destinatario,
                    soporte_key AS soporteKey,
                    soporte_etiqueta AS soporteEtiqueta,
                    soporte_estado AS estado,
                    mensaje,
                    tipo,
                    adjunto_url AS adjuntoUrl,
                    adjunto_nombre AS adjuntoNombre,
                    encuesta_json AS encuestaJson,
                    reacciones_json AS reaccionesJson,
                    editado,
                    fecha_editado AS fechaEditado,
                    editado_por AS editadoPor,
                    oculto,
                    reportado,
                    reportes,
                    responde_a_id AS respondeAId,
                    respuesta_autor AS respuestaAutor,
                    respuesta_texto AS respuestaTexto,
                    fecha
                FROM foro_mensajes
                WHERE sala <> 'PRIVADO'
                """);
        List<Object> params = new ArrayList<>();

        if ("PRIVADO".equalsIgnoreCase(toStringOrEmpty(sala))) {
            return ResponseEntity.ok(List.of());
        }

        if (sala != null && !sala.isBlank()) {
            sql.append(" AND sala = ? ");
            params.add(sala.trim().toUpperCase(Locale.ROOT));
        }
        if (q != null && !q.isBlank()) {
            sql.append("""
                    AND (
                        LOWER(COALESCE(mensaje, '')) LIKE ?
                        OR LOWER(COALESCE(usuario_nombre, '')) LIKE ?
                        OR LOWER(COALESCE(alias_visitante, '')) LIKE ?
                        OR LOWER(COALESCE(destinatario_nombre, '')) LIKE ?
                    )
                    """);
            String like = "%" + q.toLowerCase(Locale.ROOT).trim() + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }
        if (ocultos != null) {
            sql.append(" AND oculto = ? ");
            params.add(ocultos);
        }
        if (Boolean.TRUE.equals(reportados)) {
            sql.append(" AND reportado = TRUE ");
        }
        sql.append(" ORDER BY fecha DESC LIMIT 300 ");
        List<Map<String, Object>> mensajes = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        return ResponseEntity.ok(mensajes.stream().map(this::normalizarMensaje).toList());
    }

    @GetMapping("/admin/stats")
    public ResponseEntity<?> adminStats() {
        Long total = count("SELECT COUNT(*) FROM foro_mensajes");
        Long general = count("SELECT COUNT(*) FROM foro_mensajes WHERE sala = 'GENERAL'");
        Long privados = 0L; // Privacidad: el admin no puede consultar mensajes privados
        Long soporte = count("SELECT COUNT(*) FROM foro_mensajes WHERE sala = 'SOPORTE'");
        Long reportados = count("SELECT COUNT(*) FROM foro_mensajes WHERE reportado = TRUE");
        Long ocultos = count("SELECT COUNT(*) FROM foro_mensajes WHERE oculto = TRUE");
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("total", total);
        resp.put("general", general);
        resp.put("privados", privados);
        resp.put("soporte", soporte);
        resp.put("reportados", reportados);
        resp.put("ocultos", ocultos);
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/admin/mensajes/{id}/oculto")
    public ResponseEntity<?> adminOcultar(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Boolean oculto = toBoolean(body.get("oculto"), true);
        jdbcTemplate.update("UPDATE foro_mensajes SET oculto = ? WHERE id_mensaje = ?", oculto, id);
        return ResponseEntity.ok(Map.of("ok", true, "oculto", oculto));
    }

    @DeleteMapping("/admin/mensajes/{id}")
    public ResponseEntity<?> adminEliminar(@PathVariable Long id) {
        jdbcTemplate.update("DELETE FROM foro_mensajes WHERE id_mensaje = ?", id);
        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Mensaje eliminado"));
    }

    @DeleteMapping("/admin/general/limpiar")
    public ResponseEntity<?> adminLimpiarChatGeneral() {
        int eliminados = jdbcTemplate.update("DELETE FROM foro_mensajes WHERE sala = 'GENERAL'");
        messagingTemplate.convertAndSend("/topic/foro/general", Map.of("tipoEvento", "CHAT_GENERAL_LIMPIADO", "mensaje", Map.of("idMensaje", -1, "sala", "GENERAL")));
        return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Chat general limpiado correctamente", "eliminados", eliminados));
    }

    private void emitirActualizacionMensaje(Map<String, Object> mensaje, String tipoEvento) {
        String sala = toStringOrEmpty(mensaje.get("sala"));
        if ("GENERAL".equals(sala)) {
            messagingTemplate.convertAndSend("/topic/foro/general", Map.of("tipoEvento", tipoEvento, "mensaje", mensaje));
        } else if ("PRIVADO".equals(sala)) {
            Object origen = mensaje.get("idUsuario");
            Object destino = mensaje.get("idDestinatario");
            if (origen != null) messagingTemplate.convertAndSend("/topic/foro/privado/" + origen, mensaje);
            if (destino != null) messagingTemplate.convertAndSend("/topic/foro/privado/" + destino, mensaje);
        } else if ("SOPORTE".equals(sala)) {
            Object key = mensaje.get("soporteKey");
            if (key != null) messagingTemplate.convertAndSend("/topic/foro/soporte/" + key, mensaje);
            messagingTemplate.convertAndSend("/topic/foro/admin/soporte", mensaje);
        }
    }

    private boolean esPdfAdjunto(String url, String nombre) {
        String combinado = (toStringOrEmpty(url) + " " + toStringOrEmpty(nombre)).toLowerCase(Locale.ROOT);
        return combinado.contains(".pdf") || combinado.contains("application/pdf");
    }

    private Map<String, Object> obtenerMensaje(Long id) {
        return normalizarMensaje(mensajeRaw(id));
    }

    private Map<String, Object> mensajeRaw(Long id) {
        return jdbcTemplate.queryForMap("""
                SELECT
                    id_mensaje AS idMensaje,
                    sala,
                    id_usuario AS idUsuario,
                    COALESCE(usuario_nombre, alias_visitante, 'Visitante') AS autor,
                    usuario_nombre AS usuarioNombre,
                    usuario_email AS emailUsuario,
                    alias_visitante AS aliasVisitante,
                    visitante_key AS visitanteKey,
                    visitante_avatar AS fotoPerfil,
                    id_destinatario AS idDestinatario,
                    destinatario_nombre AS destinatario,
                    soporte_key AS soporteKey,
                    soporte_etiqueta AS soporteEtiqueta,
                    soporte_estado AS estado,
                    mensaje,
                    tipo,
                    adjunto_url AS adjuntoUrl,
                    adjunto_nombre AS adjuntoNombre,
                    encuesta_json AS encuestaJson,
                    reacciones_json AS reaccionesJson,
                    editado,
                    fecha_editado AS fechaEditado,
                    editado_por AS editadoPor,
                    oculto,
                    reportado,
                    reportes,
                    responde_a_id AS respondeAId,
                    respuesta_autor AS respuestaAutor,
                    respuesta_texto AS respuestaTexto,
                    fecha
                FROM foro_mensajes
                WHERE id_mensaje = ?
                """, id);
    }

    private Map<String, Object> normalizarMensaje(Map<String, Object> raw) {
        Map<String, Object> m = new LinkedHashMap<>(raw);
        String autor = nombreSeguroPublico(toStringOrEmpty(m.get("autor")));
        if ("SOPORTE".equals(toStringOrEmpty(m.get("sala"))) && "Soporte Patitas".equals(toStringOrEmpty(m.get("usuarioNombre")))) {
            autor = "Soporte Patitas";
        }
        m.put("autor", autor.isBlank() ? "Visitante" : autor);
        m.put("tipoAutor", m.get("idUsuario") == null ? "Visitante" : "Usuario registrado");
        if (toStringOrEmpty(m.get("fotoPerfil")).isBlank() && m.get("idUsuario") != null) {
            String foto = fotoPerfilUsuario(toInteger(m.get("idUsuario")));
            if (!foto.isBlank()) m.put("fotoPerfil", foto);
        }
        if (m.get("idUsuario") == null) {
            String avatar = limpiarAvatarVisitante(toStringOrEmpty(m.get("fotoPerfil")));
            if (avatar.isBlank()) avatar = avatarVisitantePorDefecto(toStringOrEmpty(m.get("aliasVisitante")));
            m.put("fotoPerfil", avatar);
        }

        String encuestaJson = toStringOrEmpty(raw.get("encuestaJson"));
        if (!encuestaJson.isBlank()) {
            try {
                m.put("encuesta", objectMapper.readValue(encuestaJson, Map.class));
            } catch (Exception e) {
                m.put("encuesta", null);
            }
        } else {
            m.put("encuesta", null);
        }

        m.put("reacciones", contarReacciones(toStringOrEmpty(raw.get("reaccionesJson"))));
        m.remove("reaccionesJson");
        m.remove("encuestaJson");
        m.remove("emailUsuario");
        m.remove("usuarioNombre");
        return m;
    }

    private String editorVisible(Principal principal, Map<String, Object> body) {
        try {
            if (principal != null) {
                Map<String, Object> usuario = obtenerUsuarioPorEmail(principal.getName());
                if (Boolean.TRUE.equals(toBoolean(usuario.get("esAdmin"), false))) return "Administrador";
                String nombre = nombreVisible(usuario);
                return nombre.isBlank() ? "Usuario" : recortar(nombre, 190);
            }
        } catch (Exception ignored) {
        }
        String alias = limpiarAlias(toStringOrEmpty(body == null ? null : body.get("alias")));
        return alias.isBlank() ? "Visitante" : recortar(alias, 190);
    }

    private boolean puedeGestionarMensaje(Map<String, Object> mensaje, Principal principal, Map<String, Object> body) {
        if (Boolean.TRUE.equals(toBoolean(mensaje.get("oculto"), false))) return false;
        if (principal != null) {
            Map<String, Object> usuario = obtenerUsuarioPorEmail(principal.getName());
            if (Boolean.TRUE.equals(toBoolean(usuario.get("esAdmin"), false))) return true;
            return Objects.equals(toInteger(usuario.get("idUsuario")), toInteger(mensaje.get("idUsuario")));
        }
        String alias = limpiarAlias(toStringOrEmpty(body.get("alias")));
        String visitanteKey = limpiarVisitanteKey(toStringOrEmpty(body.get("visitanteKey")));
        String aliasMensaje = limpiarAlias(toStringOrEmpty(mensaje.get("aliasVisitante")));
        String keyMensaje = limpiarVisitanteKey(toStringOrEmpty(mensaje.get("visitanteKey")));
        if (alias.isBlank() || visitanteKey.isBlank() || aliasMensaje.isBlank()) return false;
        if (!alias.equalsIgnoreCase(aliasMensaje)) return false;
        return keyMensaje.isBlank() || visitanteKey.equals(keyMensaje);
    }

    private Map<String, String> leerReaccionesPorActor(String raw) {
        Map<String, String> porActor = new LinkedHashMap<>();
        if (raw.isBlank()) return porActor;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = objectMapper.readValue(raw, Map.class);
            Object usuarios = parsed.get("usuarios");
            if (usuarios instanceof Map<?, ?> mapaUsuarios) {
                for (Map.Entry<?, ?> e : mapaUsuarios.entrySet()) {
                    porActor.put(toStringOrEmpty(e.getKey()), toStringOrEmpty(e.getValue()));
                }
                return porActor;
            }
            // Migración suave desde formato antiguo {"👍": 3}
            for (Map.Entry<String, Object> e : parsed.entrySet()) {
                String reaccion = e.getKey();
                Integer total = toInteger(e.getValue());
                if (total != null && total > 0) {
                    for (int i = 0; i < total; i++) {
                        porActor.put("LEGACY:" + reaccion + ":" + i, reaccion);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return porActor;
    }

    private Map<String, Integer> contarReacciones(String raw) {
        Map<String, Integer> conteo = new LinkedHashMap<>();
        for (String reaccion : leerReaccionesPorActor(raw).values()) {
            if (reaccion == null || reaccion.isBlank()) continue;
            conteo.put(reaccion, conteo.getOrDefault(reaccion, 0) + 1);
        }
        return conteo;
    }

    private String actorReaccion(Principal principal, Map<String, Object> body, HttpServletRequest request) {
        if (principal != null) {
            try {
                Map<String, Object> usuario = obtenerUsuarioPorEmail(principal.getName());
                Integer id = toInteger(usuario.get("idUsuario"));
                return id == null ? "" : "U:" + id;
            } catch (Exception ignored) {
            }
        }
        String alias = limpiarAlias(toStringOrEmpty(body.get("alias")));
        String visitanteKey = limpiarVisitanteKey(toStringOrEmpty(body.get("visitanteKey")));
        if (!alias.isBlank() && !visitanteKey.isBlank()) {
            if (!aliasDisponibleParaVisitante(alias, visitanteKey)) return "";
            return "V:" + alias.toLowerCase(Locale.ROOT) + ":" + visitanteKey;
        }
        return "";
    }

    private String soporteKey(
            Principal principal,
            String alias,
            String visitanteKey
    ) {
        if (principal != null && principal.getName() != null) {
            Map<String, Object> usuario = obtenerUsuarioPorEmail(principal.getName());
            Integer id = toInteger(usuario.get("idUsuario"));
            return id == null ? "" : "U:" + id;
        }

        String aliasLimpio = normalizarAliasKey(alias);
        String keyLimpia = limpiarVisitanteKey(visitanteKey);

        if (aliasLimpio.isBlank()) {
            return "";
        }

        if (!keyLimpia.isBlank()) {
            return "V:" + aliasLimpio.replaceAll("\\s+", "-") + ":" + keyLimpia;
        }

        return "V:" + aliasLimpio.replaceAll("\\s+", "-");
    }

    private String soporteKey(
            Principal principal,
            String alias
    ) {
        return soporteKey(principal, alias, "");
    }

    private String limpiarVisitanteKey(String valor) {
        if (valor == null) {
            return "";
        }

        String limpio = valor.trim();

        if (limpio.isBlank()) {
            return "";
        }

        limpio = limpio.replaceAll("[^a-zA-Z0-9_-]", "");

        if (limpio.length() > 80) {
            limpio = limpio.substring(0, 80);
        }

        return limpio;
    }

    private String normalizarAliasKey(String alias) {
        String limpio = limpiarAlias(alias)
                .toLowerCase(Locale.ROOT)
                .trim();

        limpio = java.text.Normalizer
                .normalize(limpio, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        return limpio.replaceAll("\\s+", " ");
    }


    private boolean esUsuarioProfesional(Map<String, Object> usuario) {
        if (usuario == null) return false;
        Integer id = toInteger(usuario.get("idUsuario"));
        return esAdmin(id) || esEspecialista(id);
    }

    private String validarContenidoProfesional(Map<String, Object> usuario, String campo, String texto) {
        if (!esUsuarioProfesional(usuario)) return null;
        String limpio = toStringOrEmpty(texto);
        if (limpio.isBlank()) return null;
        if (contienePalabraProhibida(limpio)) {
            return "No se puede guardar: el campo '" + (campo == null || campo.isBlank() ? "contenido" : campo) + "' contiene palabras no permitidas. Cámbialo antes de continuar.";
        }
        String normalizado = java.text.Normalizer.normalize(limpio, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        if (PATRONES_PELIGROSOS.matcher(limpio).find() || PATRONES_PELIGROSOS.matcher(normalizado).find()) {
            return "No se puede guardar: el campo '" + (campo == null || campo.isBlank() ? "contenido" : campo) + "' contiene código o caracteres peligrosos. Cámbialo antes de continuar.";
        }
        return null;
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

    private String fotoPerfilUsuario(Integer idUsuario) {
        if (idUsuario == null) return "";
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                    SELECT fp.foto_perfil AS fotoPerfil
                    FROM foro_perfiles fp
                    WHERE fp.id_usuario = ?
                    """, idUsuario);
            if (!rows.isEmpty()) return limpiarFotoPerfilComunidad(toStringOrEmpty(rows.get(0).get("fotoPerfil")));
        } catch (Exception ignored) {}
        return "";
    }

    private String avatarVisitantePorDefecto(String alias) {
        String[] avatares = {"🐶", "🐱", "🐰", "🐦", "🐹", "🐾", "🦊", "🐼", "🐨", "🦁", "🐯", "🐸"};
        int idx = Math.abs(toStringOrEmpty(alias).toLowerCase(Locale.ROOT).hashCode()) % avatares.length;
        return avatares[idx];
    }

    private String limpiarFotoPerfilComunidad(String valor) {
        String v = recortar(valor, 600).trim();
        if (v.isBlank()) return "";
        if (List.of("🐶", "🐱", "🐰", "🐦", "🐹", "🐾", "🦊", "🐼", "🐨", "🦁", "🐯", "🐸").contains(v)) return v;
        String legacy = limpiarAvatarVisitante(v);
        if (List.of("🐶", "🐱", "🐰", "🐦", "🐹", "🐾", "🦊", "🐼", "🐨", "🦁", "🐯", "🐸").contains(legacy)) return legacy;
        return limpiarUrl(v);
    }

    private String limpiarAvatarVisitante(String valor) {
        String v = recortar(valor, 20).trim();
        if (v.isBlank()) return "🐾";
        if (List.of("🐶", "🐱", "🐰", "🐦", "🐹", "🐾", "🦊", "🐼", "🐨", "🦁", "🐯", "🐸").contains(v)) return v;
        String lower = toStringOrEmpty(valor).toLowerCase(Locale.ROOT);
        if (lower.contains("perro")) return "🐶";
        if (lower.contains("gato")) return "🐱";
        if (lower.contains("conejo")) return "🐰";
        if (lower.contains("pajaro") || lower.contains("pájaro")) return "🐦";
        if (lower.contains("hamster") || lower.contains("hámster")) return "🐹";
        if (lower.contains("huella")) return "🐾";
        String url = limpiarUrl(valor);
        if (url.startsWith("/uploads/") || url.startsWith("http://localhost:8080/uploads/")) return url;
        return "🐾";
    }

    private boolean aliasDisponibleParaVisitante(String alias, String visitanteKey) {
        crearTablaSiNoExiste();
        String aliasKey = normalizarAliasKey(alias);
        String key = limpiarVisitanteKey(visitanteKey);
        if (aliasKey.isBlank() || key.isBlank()) return false;
        jdbcTemplate.update("DELETE FROM foro_visitantes_activos WHERE fecha_actividad < DATE_SUB(NOW(), INTERVAL 24 HOUR)");
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM foro_visitantes_activos
                WHERE alias_normalizado = ? AND visitante_key <> ?
                """, Integer.class, aliasKey, key);
        return total == null || total == 0;
    }

    private void registrarVisitanteActivo(String alias, String visitanteKey, String avatar) {
        String aliasKey = normalizarAliasKey(alias);
        String key = limpiarVisitanteKey(visitanteKey);
        if (aliasKey.isBlank() || key.isBlank()) return;
        jdbcTemplate.update("""
                INSERT INTO foro_visitantes_activos (visitante_key, alias_normalizado, alias_visible, avatar)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    alias_normalizado = VALUES(alias_normalizado),
                    alias_visible = VALUES(alias_visible),
                    avatar = VALUES(avatar),
                    fecha_actividad = CURRENT_TIMESTAMP
                """, key, aliasKey, limpiarAlias(alias), limpiarAvatarVisitante(avatar));
    }

    private boolean relacionBloqueada(Integer a, Integer b) {
        if (a == null || b == null) return false;
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM foro_bloqueos
                WHERE (id_bloqueador = ? AND id_bloqueado = ?)
                   OR (id_bloqueador = ? AND id_bloqueado = ?)
                """, Integer.class, a, b, b, a);
        return total != null && total > 0;
    }

    private String normalizarEtiquetaSoporte(String etiqueta) {
        String e = recortar(etiqueta, 80).trim();
        if (e.isBlank()) return "General";
        e = e.replaceAll("[<>\\\"\'`{}]", "");
        if (e.isBlank() || contienePalabraProhibida(e) || pareceEmail(e)) return "General";
        return e;
    }

    private boolean relacionPrivadaAceptada(Integer a, Integer b) {
        if (a == null || b == null) return false;
        if (relacionBloqueada(a, b)) return false;
        if (!privadoPermitido(a, b)) return false;
        if ((esAdmin(a) && esEspecialista(b)) || (esAdmin(b) && esEspecialista(a))) return true;
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM foro_solicitudes_privado
                WHERE estado = 'ACEPTADA'
                  AND ((id_solicitante = ? AND id_destinatario = ?) OR (id_solicitante = ? AND id_destinatario = ?))
                """, Integer.class, a, b, b, a);
        return total != null && total > 0;
    }

    private String estadoRelacionPrivada(Integer actual, Integer otro) {
        if (actual == null || otro == null) return "";
        if (relacionBloqueada(actual, otro)) return "BLOQUEADA";
        if (!privadoPermitido(actual, otro)) return "NO_PERMITIDO";
        if ((esAdmin(actual) && esEspecialista(otro)) || (esAdmin(otro) && esEspecialista(actual))) return "ACEPTADA";
        List<Map<String, Object>> estados = jdbcTemplate.queryForList("""
                SELECT estado
                FROM foro_solicitudes_privado
                WHERE (id_solicitante = ? AND id_destinatario = ?)
                   OR (id_solicitante = ? AND id_destinatario = ?)
                ORDER BY fecha DESC
                LIMIT 1
                """, actual, otro, otro, actual);
        return estados.isEmpty() ? "" : toStringOrEmpty(estados.get(0).get("estado"));
    }

    private Map<String, Object> obtenerUsuarioPorEmail(String email) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    COALESCE(fp.nombre_publico, u.nombre) AS nombre,
                    u.email,
                    fp.foto_perfil AS fotoPerfil,
                    fp.biografia AS biografia,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA')
                    ) AS esEspecialista
                FROM usuarios u
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                WHERE u.email = ?
                """, email);
        if (usuarios.isEmpty()) throw new RuntimeException("Usuario no encontrado");
        return usuarios.get(0);
    }

    private Map<String, Object> obtenerUsuarioPorId(Integer idUsuario) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    COALESCE(fp.nombre_publico, u.nombre) AS nombre,
                    u.email,
                    fp.foto_perfil AS fotoPerfil,
                    fp.biografia AS biografia,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN')
                    ) AS esAdmin,
                    EXISTS(
                        SELECT 1
                        FROM usuario_roles ur
                        JOIN roles r ON r.id_rol = ur.id_rol
                        WHERE ur.id_usuario = u.id_usuario
                          AND (r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA')
                    ) AS esEspecialista
                FROM usuarios u
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                WHERE u.id_usuario = ?
                """, idUsuario);
        if (usuarios.isEmpty()) throw new RuntimeException("Usuario destinatario no encontrado");
        return usuarios.get(0);
    }

    private Integer obtenerIdPrimerAdmin() {
        List<Map<String, Object>> admins = jdbcTemplate.queryForList("""
                SELECT u.id_usuario AS idUsuario
                FROM usuarios u
                JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
                JOIN roles r ON r.id_rol = ur.id_rol
                WHERE r.nombre = 'ADMIN' OR r.nombre = 'ROLE_ADMIN'
                ORDER BY u.id_usuario ASC
                LIMIT 1
                """);
        return admins.isEmpty() ? null : toInteger(admins.get(0).get("idUsuario"));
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

    private String nombreVisible(Map<String, Object> usuario) {
        if (usuario == null) return "Visitante";
        if (Boolean.TRUE.equals(toBoolean(usuario.get("esAdmin"), false))) return "Soporte Patitas";
        String nombre = toStringOrEmpty(usuario.get("nombre"));
        Integer id = toInteger(usuario.get("idUsuario"));
        if (!nombre.isBlank() && !pareceEmail(nombre)) return recortar(nombre, 60);
        return id == null ? "Usuario" : "Usuario " + id;
    }

    private String nombreSeguroPublico(String valor) {
        String texto = toStringOrEmpty(valor);
        if (texto.isBlank() || pareceEmail(texto)) return "";
        return recortar(texto, 80);
    }


    private Map<String, Object> respuestaVacia() {
        Map<String, Object> vacia = new LinkedHashMap<>();
        vacia.put("id", null);
        vacia.put("autor", null);
        vacia.put("texto", null);
        return vacia;
    }

    private Map<String, Object> construirRespuestaMeta(Map<String, Object> body) {
        Long id = toLong(body == null ? null : body.get("respondeAId"));
        if (id == null || id <= 0) return respuestaVacia();
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                    SELECT
                        id_mensaje AS idMensaje,
                        COALESCE(usuario_nombre, alias_visitante, 'Usuario') AS autor,
                        mensaje,
                        tipo,
                        adjunto_nombre AS adjuntoNombre
                    FROM foro_mensajes
                    WHERE id_mensaje = ? AND oculto = FALSE
                    LIMIT 1
                    """, id);
            if (rows.isEmpty()) return respuestaVacia();
            Map<String, Object> original = rows.get(0);
            String autor = nombreSeguroPublico(toStringOrEmpty(original.get("autor")));
            String texto = sanitizarMensaje(toStringOrEmpty(original.get("mensaje")));
            if (texto.isBlank()) {
                String tipo = toStringOrEmpty(original.get("tipo"));
                String adjunto = toStringOrEmpty(original.get("adjuntoNombre"));
                texto = adjunto.isBlank() ? (tipo.isBlank() ? "Mensaje" : tipo) : "Archivo: " + adjunto;
            }
            Map<String, Object> respuesta = new LinkedHashMap<>();
            respuesta.put("id", id);
            respuesta.put("autor", recortar(autor.isBlank() ? "Usuario" : autor, 190));
            respuesta.put("texto", recortar(texto, 255));
            return respuesta;
        } catch (Exception e) {
            return respuestaVacia();
        }
    }

    private Long toLong(Object valor) {
        if (valor == null) return null;
        try { return Long.parseLong(String.valueOf(valor)); } catch (Exception e) { return null; }
    }

    private boolean pareceEmail(String texto) {
        return texto != null && EMAIL_PATTERN.matcher(texto).find();
    }

    private String sanitizarMensaje(String texto) {
        String limpio = recortar(texto, MAX_TEXTO);
        limpio = EMAIL_PATTERN.matcher(limpio).replaceAll("[correo oculto]");
        for (String palabra : PALABRAS_PROHIBIDAS) {
            limpio = limpio.replaceAll("(?iu)(?<![\\p{L}\\p{N}])" + Pattern.quote(palabra) + "(?![\\p{L}\\p{N}])", "****");
        }
        return limpio.trim();
    }

    private boolean contienePalabraProhibida(String texto) {
        String t = toStringOrEmpty(texto).toLowerCase(Locale.ROOT);
        for (String palabra : PALABRAS_PROHIBIDAS) {
            if (Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])" + Pattern.quote(palabra) + "(?![\\p{L}\\p{N}])").matcher(t).find()) return true;
        }
        return false;
    }

    private boolean nombreArchivoSospechoso(String nombre) {
        String n = toStringOrEmpty(nombre).toLowerCase(Locale.ROOT);
        for (String p : NOMBRES_ARCHIVO_SOSPECHOSOS) {
            if (n.contains(p)) return true;
        }
        return false;
    }

    private String limpiarAlias(String alias) {
        String limpio = recortar(alias, MAX_ALIAS).trim().replaceAll("\\s+", " ");
        if (limpio.length() < 2) return "";
        if (pareceEmail(limpio) || EMAIL_PATTERN.matcher(limpio).find()) return "";
        return limpio;
    }

    private boolean nombreVisitanteValido(String alias) {
        String limpio = toStringOrEmpty(alias).trim().replaceAll("\\s+", " ");
        if (limpio.length() < 2 || limpio.length() > MAX_ALIAS) return false;
        if (pareceEmail(limpio) || EMAIL_PATTERN.matcher(limpio).find()) return false;
        if (Pattern.compile("\\p{N}", Pattern.UNICODE_CHARACTER_CLASS).matcher(limpio).find()) return false;
        return Pattern.compile("^[\\p{L}ÁÉÍÓÚÜÑáéíóúüñÀ-ÿ ]+$", Pattern.UNICODE_CHARACTER_CLASS).matcher(limpio).matches();
    }

    private boolean textoEncuestaPermitido(String texto) {
        String limpio = toStringOrEmpty(texto).trim();
        if (limpio.isBlank()) return false;
        if (Pattern.compile("[<>/\\=;:\\[\\]{}|`~^*_#@$&+\\\",.]").matcher(limpio).find()) return false;
        return Pattern.compile("^[\\p{L}\\p{N}ÁÉÍÓÚÜÑáéíóúüñÀ-ÿ ?¿¡!%()]+$", Pattern.UNICODE_CHARACTER_CLASS).matcher(limpio).matches();
    }

    private String normalizarTipo(String tipo) {
        String t = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        return switch (t) {
            case "IMAGEN", "GIF", "STICKER", "ARCHIVO", "ENCUESTA" -> t;
            default -> "TEXTO";
        };
    }

    private String construirEncuestaJson(Object valor) {
        try {
            if (!(valor instanceof Map<?, ?> map)) return null;
            String pregunta = recortar(toStringOrEmpty(map.get("pregunta")).trim(), 200);
            if (!textoEncuestaPermitido(pregunta)) return null;
            Object opcionesRaw = map.get("opciones");
            if (!(opcionesRaw instanceof List<?> lista)) return null;
            List<Map<String, Object>> opciones = new ArrayList<>();
            for (Object o : lista) {
                String texto = recortar(toStringOrEmpty(o).trim(), 120);
                if (!texto.isBlank()) {
                    if (!textoEncuestaPermitido(texto)) return null;
                    opciones.add(Map.of("texto", texto, "votos", 0));
                }
            }
            if (opciones.size() < 2 || opciones.size() > 6) return null;
            return objectMapper.writeValueAsString(Map.of("pregunta", pregunta, "opciones", opciones));
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizarReaccion(String reaccion) {
        String r = toStringOrEmpty(reaccion).trim();
        return switch (r) {
            case "👍", "❤️", "😂", "😮", "😢", "👎", "🐾", "🔥", "🥰", "👏", "🙏", "✅", "💚", "🦴", "🎉", "🙌", "😆", "😡", "🤔", "⭐", "💯" -> r;
            default -> "";
        };
    }

    private String limpiarUrl(String url) {
        String u = recortar(url, 600).trim();
        if (u.isBlank()) return "";
        if (u.startsWith("http://localhost:8080/uploads/") || u.startsWith("/uploads/") ||
                u.startsWith("https://media.giphy.com/") || u.startsWith("https://media.tenor.com/") ||
                u.startsWith("https://media0.giphy.com/") || u.startsWith("https://media1.giphy.com/") ||
                u.startsWith("https://media2.giphy.com/") || u.startsWith("https://media3.giphy.com/") ||
                u.startsWith("https://media4.giphy.com/")) return u;
        return "";
    }

    private Long count(String sql) {
        Long c = jdbcTemplate.queryForObject(sql, Long.class);
        return c == null ? 0L : c;
    }

    private String blankToNull(String valor) {
        return valor == null || valor.isBlank() ? null : valor;
    }

    private String recortar(String texto, int max) {
        if (texto == null) return "";
        String t = texto.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private String toStringOrEmpty(Object valor) {
        if (valor == null) return "";
        return valor.toString().trim();
    }

    private Integer toInteger(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Integer i) return i;
        if (valor instanceof Number n) return n.intValue();
        try { return Integer.parseInt(valor.toString()); } catch (Exception e) { return null; }
    }

    private Boolean toBoolean(Object valor, boolean defecto) {
        if (valor == null) return defecto;
        if (valor instanceof Boolean b) return b;
        if (valor instanceof Number n) return n.intValue() != 0;
        String texto = valor.toString().trim();
        if (texto.isBlank()) return defecto;
        return Boolean.parseBoolean(texto);
    }
}
