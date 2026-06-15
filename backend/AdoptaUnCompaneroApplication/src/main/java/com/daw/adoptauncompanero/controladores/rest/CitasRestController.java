package com.daw.adoptauncompanero.controladores.rest;

import java.io.ByteArrayOutputStream;
import java.security.Principal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.itextpdf.text.Document;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.servicio.interfaces.EmailService;
import com.daw.adoptauncompanero.servicio.util.CitaPdfGenerator;

import jakarta.annotation.PostConstruct;

@RestController
@RequestMapping("/api/citas")
@CrossOrigin(origins = "http://localhost:5173")
public class CitasRestController {

    private final JdbcTemplate jdbcTemplate;
    private final EmailService emailService;

    public CitasRestController(
            JdbcTemplate jdbcTemplate,
            EmailService emailService
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.emailService = emailService;
    }

    @PostConstruct
    public void prepararBaseDatosCitas() {
        ejecutarSeguro("""
                CREATE TABLE IF NOT EXISTS especialistas_cita (
                    id_especialista INT AUTO_INCREMENT PRIMARY KEY,
                    nombre VARCHAR(150) NOT NULL,
                    especialidad VARCHAR(120) NOT NULL,
                    tipo VARCHAR(60) NOT NULL DEFAULT 'VETERINARIO',
                    email VARCHAR(190) NULL,
                    telefono VARCHAR(50) NULL,
                    descripcion TEXT NULL,
                    activo TINYINT(1) NOT NULL DEFAULT 1
                )
                """);

        ejecutarSeguro("ALTER TABLE citas_adopcion MODIFY id_solicitud INT NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN tipo_cita VARCHAR(60) NOT NULL DEFAULT 'ADOPCION'");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN id_usuario_directo INT NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN id_especialista INT NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN nombre_mascota VARCHAR(150) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN especie_mascota VARCHAR(80) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN edad_mascota VARCHAR(50) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN sexo_mascota VARCHAR(50) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN peso_mascota VARCHAR(50) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN motivo_consulta VARCHAR(190) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN sintomas TEXT NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN historial_medico TEXT NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN preferencia_horaria VARCHAR(120) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN lugar VARCHAR(255) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN estado VARCHAR(50) NOT NULL DEFAULT 'SOLICITADA'");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN pdf_cita VARCHAR(500) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN email_cita_enviado TINYINT(1) NOT NULL DEFAULT 0");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN motivo_cancelacion TEXT NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN cancelada_por VARCHAR(40) NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN fecha_cancelacion DATETIME NULL");
        ejecutarSeguro("ALTER TABLE citas_adopcion ADD COLUMN cancelacion_notificada TINYINT(1) NOT NULL DEFAULT 0");
        limpiarCitasCanceladasAntiguas();


        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN id_usuario INT NULL");

        ejecutarSeguro("""
                CREATE TABLE IF NOT EXISTS citas_especialista_bloqueos (
                    id_bloqueo BIGINT AUTO_INCREMENT PRIMARY KEY,
                    id_especialista INT NOT NULL,
                    inicio DATETIME NOT NULL,
                    fin DATETIME NOT NULL,
                    motivo VARCHAR(255) NULL,
                    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_bloqueo_especialista (id_especialista, inicio, fin)
                )
                """);

        prepararUsuariosEspecialistas();

        Integer totalEspecialistas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM especialistas_cita",
                Integer.class
        );

        if (totalEspecialistas == null || totalEspecialistas == 0) {
            jdbcTemplate.update("""
                    INSERT INTO especialistas_cita
                    (nombre, especialidad, tipo, email, telefono, descripcion, activo)
                    VALUES
                    ('Dra. Laura Martín', 'Veterinaria general', 'VETERINARIO', 'veterinaria@adopta.com', '+34 600 111 222', 'Revisiones generales, vacunas, prevención y orientación clínica básica.', 1),
                    ('Dr. Sergio Pérez', 'Etología y comportamiento', 'ESPECIALISTA', 'etologia@adopta.com', '+34 600 333 444', 'Especialista en conducta, adaptación al hogar, ansiedad y socialización.', 1),
                    ('Dra. Ana Ruiz', 'Nutrición animal', 'ESPECIALISTA', 'nutricion@adopta.com', '+34 600 555 666', 'Asesoramiento sobre alimentación, peso, dietas y cuidados nutricionales.', 1),
                    ('Dra. Marta Gómez', 'Veterinaria felina', 'VETERINARIO', 'felina@adopta.com', '+34 600 777 888', 'Atención especializada para gatos, revisiones y cuidados preventivos.', 1)
                    """);
        }
    }

    private void ejecutarSeguro(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception ignored) {
            // La columna o tabla ya existe. No se interrumpe el arranque.
        }
    }

    private void limpiarCitasCanceladasAntiguas() {
        try {
            jdbcTemplate.update("""
                    DELETE FROM citas_adopcion
                    WHERE COALESCE(estado, '') = 'CANCELADA'
                      AND fecha_cancelacion IS NOT NULL
                      AND fecha_cancelacion < DATE_SUB(NOW(), INTERVAL 24 HOUR)
                    """);
        } catch (Exception ignored) {
        }
    }

    private void prepararUsuariosEspecialistas() {
        String hash = "$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6";

        ejecutarSeguro("INSERT IGNORE INTO roles (nombre) VALUES ('ESPECIALISTA')");

        crearUsuarioEspecialista("Dra. Laura Martín", "veterinaria@adopta.com", "923300101", "Centro AdoptaUnCompañero", hash);
        crearUsuarioEspecialista("Dr. Sergio Pérez", "etologia@adopta.com", "923300102", "Centro AdoptaUnCompañero", hash);
        crearUsuarioEspecialista("Dra. Ana Ruiz", "nutricion@adopta.com", "923300103", "Centro AdoptaUnCompañero", hash);
        crearUsuarioEspecialista("Dra. Marta Gómez", "felina@adopta.com", "923300104", "Centro AdoptaUnCompañero", hash);

        vincularEspecialista("veterinaria@adopta.com");
        vincularEspecialista("etologia@adopta.com");
        vincularEspecialista("nutricion@adopta.com");
        vincularEspecialista("felina@adopta.com");
    }

    private void crearUsuarioEspecialista(String nombre, String email, String telefono, String direccion, String hash) {
        try {
            jdbcTemplate.update("""
                    INSERT IGNORE INTO usuarios (nombre, email, password, telefono, direccion)
                    VALUES (?, ?, ?, ?, ?)
                    """, nombre, email, hash, telefono, direccion);

            jdbcTemplate.update("""
                    INSERT IGNORE INTO usuario_roles (id_usuario, id_rol)
                    SELECT u.id_usuario, r.id_rol
                    FROM usuarios u
                    JOIN roles r ON r.nombre = 'ESPECIALISTA'
                    WHERE u.email = ?
                    """, email);
        } catch (Exception ignored) {
        }
    }

    private void vincularEspecialista(String email) {
        try {
            jdbcTemplate.update("""
                    UPDATE especialistas_cita e
                    JOIN usuarios u ON LOWER(u.email) = LOWER(e.email)
                    SET e.id_usuario = u.id_usuario
                    WHERE LOWER(e.email) = LOWER(?)
                    """, email);
        } catch (Exception ignored) {
        }
    }

    @GetMapping("/especialistas")
    public ResponseEntity<?> listarEspecialistas() {
        try {
            return ResponseEntity.ok(jdbcTemplate.queryForList("""
                    SELECT
                        id_especialista AS idEspecialista,
                        nombre,
                        especialidad,
                        tipo,
                        email,
                        telefono,
                        descripcion,
                        imagen,
                        resumen,
                        historia,
                        experiencia,
                        formacion,
                        horario,
                        servicios,
                        activo,
                        visible,
                        orden
                    FROM especialistas_cita
                    WHERE activo = 1
                      AND visible = 1
                    ORDER BY orden ASC, tipo, especialidad, nombre
                    """));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando especialistas: " + e.getMessage()
            ));
        }
    }


    @GetMapping("/especialistas/{idEspecialista}/disponibilidad")
    public ResponseEntity<?> disponibilidadEspecialista(
            @PathVariable Integer idEspecialista,
            @RequestParam(required = false) String inicio,
            @RequestParam(required = false, defaultValue = "false") boolean publico
    ) {
        try {
            obtenerEspecialista(idEspecialista);
            LocalDate desde = inicio == null || inicio.isBlank() ? LocalDate.now() : LocalDate.parse(inicio);
            return ResponseEntity.ok(generarAgendaDosSemanas(idEspecialista, desde, publico));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo cargar la disponibilidad: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // LISTAR ADMIN
    // =====================================================

    @GetMapping
    public ResponseEntity<?> listar() {
        try {
            return ResponseEntity.ok(listarCitas(null, false));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando citas: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // CITAS DEL CLIENTE LOGUEADO
    // =====================================================

    @GetMapping("/mias")
    public ResponseEntity<?> listarMias(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "Usuario no autenticado"
            ));
        }

        try {
            limpiarCitasCanceladasAntiguas();
            Integer idUsuario = obtenerIdUsuario(principal.getName());
            return ResponseEntity.ok(listarCitas(idUsuario, true));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando tus citas: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Integer id) {
        try {
            List<Map<String, Object>> citas = jdbcTemplate.queryForList(sqlBaseCitas() + " WHERE c.id_cita = ?", id);

            if (citas.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Cita no encontrada"
                ));
            }

            return ResponseEntity.ok(citas.get(0));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error obteniendo cita: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // CREAR CITA DE CLIENTE CON VETERINARIO / ESPECIALISTA
    // =====================================================

    @PostMapping("/cliente")
    public ResponseEntity<?> crearCitaCliente(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "Debes iniciar sesión para solicitar una cita"
            ));
        }

        try {
            Integer idUsuario = obtenerIdUsuario(principal.getName());
            Integer idEspecialista = toInteger(body.get("idEspecialista"));
            LocalDateTime fechaCita = toLocalDateTime(body.get("fechaCita"));
            String lugar = valor(body.get("lugar"), "Centro veterinario colaborador");
            String nombreMascota = toStringOrEmpty(body.get("nombreMascota"));
            String especieMascota = toStringOrEmpty(body.get("especieMascota"));
            String edadMascota = toStringOrEmpty(body.get("edadMascota"));
            String sexoMascota = toStringOrEmpty(body.get("sexoMascota"));
            String pesoMascota = toStringOrEmpty(body.get("pesoMascota"));
            String motivoConsulta = toStringOrEmpty(body.get("motivoConsulta"));
            String sintomas = toStringOrEmpty(body.get("sintomas"));
            String historialMedico = toStringOrEmpty(body.get("historialMedico"));
            String preferenciaHoraria = toStringOrEmpty(body.get("preferenciaHoraria"));
            String observaciones = toStringOrEmpty(body.get("observaciones"));

            if (idEspecialista == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Selecciona un especialista o veterinario"));
            }

            if (fechaCita == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Selecciona fecha y hora para la cita"));
            }

            if (nombreMascota.isBlank() || especieMascota.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica el nombre y la especie de tu mascota"));
            }

            if (motivoConsulta.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica el motivo principal de la consulta"));
            }

            if (!esNumeroOpcional(edadMascota) || !esNumeroOpcional(pesoMascota)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La edad y el peso aproximado solo pueden contener números"));
            }

            Map<String, Object> especialista = obtenerEspecialista(idEspecialista);

            if (!esFranjaReservable(idEspecialista, fechaCita)) {
                return ResponseEntity.status(409).body(Map.of(
                        "ok", false,
                        "mensaje", "Esa hora ya no está disponible. Elige otra franja libre."
                ));
            }

            Map<String, Object> usuarioCita = obtenerDatosUsuario(idUsuario);

            jdbcTemplate.update("""
                    INSERT INTO citas_adopcion
                    (
                        fecha_cita,
                        lugar,
                        observaciones,
                        estado,
                        id_solicitud,
                        tipo_cita,
                        id_usuario_directo,
                        id_especialista,
                        nombre_mascota,
                        especie_mascota,
                        edad_mascota,
                        sexo_mascota,
                        peso_mascota,
                        motivo_consulta,
                        sintomas,
                        historial_medico,
                        preferencia_horaria
                    )
                    VALUES (?, ?, ?, 'PROGRAMADA', NULL, 'VETERINARIA', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    Timestamp.valueOf(fechaCita),
                    lugar,
                    observaciones,
                    idUsuario,
                    idEspecialista,
                    nombreMascota,
                    especieMascota,
                    normalizarNumeroOpcional(edadMascota),
                    sexoMascota,
                    normalizarNumeroOpcional(pesoMascota),
                    motivoConsulta,
                    sintomas,
                    historialMedico,
                    preferenciaHoraria
            );

            Integer idCita = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);

            registrarNotificacionCliente(
                    idUsuario,
                    idCita,
                    fechaCita,
                    nombreMascota,
                    String.valueOf(especialista.get("nombre")),
                    motivoConsulta
            );

            ResultadoEmail resultadoEmail = enviarEmailCitaVeterinariaConPdf(
                    usuarioCita,
                    especialista,
                    idCita,
                    fechaCita,
                    nombreMascota,
                    especieMascota,
                    motivoConsulta,
                    sintomas,
                    lugar
            );

            try {
                jdbcTemplate.update(
                        "UPDATE citas_adopcion SET email_cita_enviado = ?, pdf_cita = ? WHERE id_cita = ?",
                        resultadoEmail.enviado() ? 1 : 0,
                        "resguardo_cita_" + idCita + ".pdf",
                        idCita
                );
            } catch (Exception ignored) {
            }

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", resultadoEmail.enviado()
                            ? "Cita reservada correctamente. Te hemos enviado un resguardo PDF por correo."
                            : "Cita reservada correctamente. No se pudo enviar el correo: " + resultadoEmail.error(),
                    "idCita", idCita,
                    "emailEnviado", resultadoEmail.enviado()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error solicitando cita: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/mias/{id}/cancelar")
    public ResponseEntity<?> cancelarCitaCliente(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            Integer idUsuario = obtenerIdUsuario(principal.getName());
            String motivo = toStringOrEmpty(body.get("motivo"));
            if (motivo.length() < 8) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica el motivo de cancelación con un poco más de detalle"));
            }

            List<Map<String, Object>> citas = jdbcTemplate.queryForList(sqlBaseCitas() + """
                    WHERE c.id_cita = ?
                      AND COALESCE(c.id_usuario_directo, s.id_usuario) = ?
                    LIMIT 1
                    """, id, idUsuario);

            if (citas.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Cita no encontrada en tu cuenta"));
            }

            Map<String, Object> cita = citas.get(0);
            String estadoActual = valor(cita.get("estado"), "PROGRAMADA");
            if ("CANCELADA".equalsIgnoreCase(estadoActual)) {
                return ResponseEntity.ok(Map.of("ok", true, "mensaje", "La cita ya estaba cancelada"));
            }

            jdbcTemplate.update("""
                    UPDATE citas_adopcion
                    SET estado = 'CANCELADA', motivo_cancelacion = ?, cancelada_por = 'CLIENTE', fecha_cancelacion = NOW(), cancelacion_notificada = 1
                    WHERE id_cita = ?
                    """, motivo, id);

            notificarCancelacionClienteAEspecialista(cita, motivo);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Cita cancelada correctamente. La hora queda libre para otros clientes y avisamos al profesional."
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo cancelar la cita: " + e.getMessage()));
        }
    }

    // =====================================================
    // CREAR / ACTUALIZAR CITA DE ADOPCIÓN DESDE ADMIN
    // =====================================================

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Map<String, Object> body) {
        try {
            Integer idSolicitud = toInteger(body.get("idSolicitud"));
            LocalDateTime fechaCita = toLocalDateTime(body.get("fechaCita"));
            String lugar = toStringOrEmpty(body.get("lugar"));
            String observaciones = toStringOrEmpty(body.get("observaciones"));
            String estado = normalizarEstado(body.get("estado"));
            Integer idEspecialista = toInteger(body.get("idEspecialista"));

            if (idSolicitud == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La solicitud es obligatoria"));
            }

            if (fechaCita == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La fecha de la cita es obligatoria"));
            }

            Map<String, Object> datosSolicitud = obtenerDatosSolicitud(idSolicitud);

            jdbcTemplate.update("""
                    INSERT INTO citas_adopcion
                    (
                        fecha_cita,
                        lugar,
                        observaciones,
                        estado,
                        id_solicitud,
                        tipo_cita,
                        id_especialista
                    )
                    VALUES (?, ?, ?, ?, ?, 'ADOPCION', ?)
                    """,
                    Timestamp.valueOf(fechaCita),
                    lugar,
                    observaciones,
                    estado,
                    idSolicitud,
                    idEspecialista
            );

            Integer idCita = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);

            ResultadoEmail resultadoEmail = enviarEmailCita(idCita, datosSolicitud, fechaCita, lugar, observaciones);
            registrarNotificacionCita(datosSolicitud, idSolicitud, fechaCita, lugar, observaciones, resultadoEmail.enviado());

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", resultadoEmail.enviado()
                            ? "Cita creada y correo enviado correctamente"
                            : "Cita creada, pero no se pudo enviar el correo: " + resultadoEmail.error(),
                    "idCita", idCita,
                    "emailEnviado", resultadoEmail.enviado()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error creando cita: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> body
    ) {
        try {
            Integer existe = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM citas_adopcion WHERE id_cita = ?", Integer.class, id);

            if (existe == null || existe == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Cita no encontrada"));
            }

            List<Map<String, Object>> actual = jdbcTemplate.queryForList("SELECT tipo_cita, id_solicitud FROM citas_adopcion WHERE id_cita = ?", id);
            String tipoActual = actual.isEmpty() ? "ADOPCION" : valor(actual.get(0).get("tipo_cita"), "ADOPCION");

            LocalDateTime fechaCita = toLocalDateTime(body.get("fechaCita"));
            String lugar = toStringOrEmpty(body.get("lugar"));
            String observaciones = toStringOrEmpty(body.get("observaciones"));
            String estado = normalizarEstado(body.get("estado"));
            Integer idEspecialista = toInteger(body.get("idEspecialista"));

            if (fechaCita == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La fecha de la cita es obligatoria"));
            }

            if ("VETERINARIA".equalsIgnoreCase(tipoActual)) {
                jdbcTemplate.update("""
                        UPDATE citas_adopcion
                        SET
                            fecha_cita = ?,
                            lugar = ?,
                            observaciones = ?,
                            estado = ?,
                            id_especialista = ?,
                            nombre_mascota = ?,
                            especie_mascota = ?,
                            edad_mascota = ?,
                            sexo_mascota = ?,
                            peso_mascota = ?,
                            motivo_consulta = ?,
                            sintomas = ?,
                            historial_medico = ?,
                            preferencia_horaria = ?
                        WHERE id_cita = ?
                        """,
                        Timestamp.valueOf(fechaCita),
                        lugar,
                        observaciones,
                        estado,
                        idEspecialista,
                        toStringOrEmpty(body.get("nombreMascota")),
                        toStringOrEmpty(body.get("especieMascota")),
                        normalizarNumeroOpcional(body.get("edadMascota")),
                        toStringOrEmpty(body.get("sexoMascota")),
                        normalizarNumeroOpcional(body.get("pesoMascota")),
                        toStringOrEmpty(body.get("motivoConsulta")),
                        toStringOrEmpty(body.get("sintomas")),
                        toStringOrEmpty(body.get("historialMedico")),
                        toStringOrEmpty(body.get("preferenciaHoraria")),
                        id
                );

                return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Cita veterinaria actualizada correctamente", "idCita", id));
            }

            Integer idSolicitud = toInteger(body.get("idSolicitud"));

            if (idSolicitud == null) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La solicitud es obligatoria"));
            }

            Map<String, Object> datosSolicitud = obtenerDatosSolicitud(idSolicitud);

            jdbcTemplate.update("""
                    UPDATE citas_adopcion
                    SET
                        fecha_cita = ?,
                        lugar = ?,
                        observaciones = ?,
                        estado = ?,
                        id_solicitud = ?,
                        id_especialista = ?
                    WHERE id_cita = ?
                    """,
                    Timestamp.valueOf(fechaCita),
                    lugar,
                    observaciones,
                    estado,
                    idSolicitud,
                    idEspecialista,
                    id
            );

            ResultadoEmail resultadoEmail = enviarEmailCita(id, datosSolicitud, fechaCita, lugar, observaciones);
            registrarNotificacionCita(datosSolicitud, idSolicitud, fechaCita, lugar, observaciones, resultadoEmail.enviado());

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", resultadoEmail.enviado()
                            ? "Cita actualizada y correo enviado correctamente"
                            : "Cita actualizada, pero no se pudo enviar el correo: " + resultadoEmail.error(),
                    "idCita", id,
                    "emailEnviado", resultadoEmail.enviado()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error actualizando cita: " + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> borrar(@PathVariable Integer id) {
        try {
            Integer existe = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM citas_adopcion WHERE id_cita = ?", Integer.class, id);

            if (existe == null || existe == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Cita no encontrada"));
            }

            jdbcTemplate.update("DELETE FROM citas_adopcion WHERE id_cita = ?", id);

            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Cita eliminada correctamente"));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error eliminando cita: " + e.getMessage()));
        }
    }


    // =====================================================
    // PANEL DEL ESPECIALISTA / VETERINARIO
    // =====================================================

    @GetMapping("/especialista/mias")
    public ResponseEntity<?> listarCitasEspecialista(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            limpiarCitasCanceladasAntiguas();
            Map<String, Object> especialista = obtenerEspecialistaPorEmail(principal.getName());
            Integer idEspecialista = toInteger(especialista.get("idEspecialista"));

            return ResponseEntity.ok(jdbcTemplate.queryForList(sqlBaseCitas() + """
                    WHERE c.id_especialista = ?
                    ORDER BY c.fecha_cita ASC, c.id_cita ASC
                    """, idEspecialista));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudieron cargar tus citas: " + e.getMessage()));
        }
    }

    @PutMapping("/especialista/{id}/estado")
    public ResponseEntity<?> actualizarEstadoEspecialista(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            Map<String, Object> especialista = obtenerEspecialistaPorEmail(principal.getName());
            Integer idEspecialista = toInteger(especialista.get("idEspecialista"));
            String estado = normalizarEstadoCita(toStringOrEmpty(body.get("estado")));

            Integer total = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM citas_adopcion WHERE id_cita = ? AND id_especialista = ?",
                    Integer.class,
                    id,
                    idEspecialista
            );

            if (total == null || total == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "La cita no existe o no pertenece a tu agenda"));
            }

            if ("CANCELADA".equalsIgnoreCase(estado)) {
                String motivoCancelacion = toStringOrEmpty(body.get("motivoCancelacion"));
                if (motivoCancelacion.isBlank()) {
                    motivoCancelacion = toStringOrEmpty(body.get("observaciones"));
                }
                if (motivoCancelacion.length() < 8) {
                    return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Para cancelar una cita debes escribir el motivo"));
                }

                List<Map<String, Object>> citas = jdbcTemplate.queryForList(sqlBaseCitas() + """
                        WHERE c.id_cita = ? AND c.id_especialista = ?
                        LIMIT 1
                        """, id, idEspecialista);

                jdbcTemplate.update("""
                        UPDATE citas_adopcion
                        SET estado = 'CANCELADA', observaciones = COALESCE(NULLIF(?, ''), observaciones),
                            motivo_cancelacion = ?, cancelada_por = 'ESPECIALISTA', fecha_cancelacion = NOW(), cancelacion_notificada = 1
                        WHERE id_cita = ? AND id_especialista = ?
                        """, toStringOrEmpty(body.get("observaciones")), motivoCancelacion, id, idEspecialista);

                if (!citas.isEmpty()) {
                    notificarCancelacionEspecialistaACliente(citas.get(0), motivoCancelacion);
                }

                return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Cita cancelada. La franja vuelve a quedar libre."));
            }

            jdbcTemplate.update("""
                    UPDATE citas_adopcion
                    SET estado = ?, observaciones = COALESCE(NULLIF(?, ''), observaciones)
                    WHERE id_cita = ? AND id_especialista = ?
                    """, estado, toStringOrEmpty(body.get("observaciones")), id, idEspecialista);

            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Cita actualizada correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo actualizar la cita: " + e.getMessage()));
        }
    }

    @GetMapping("/especialista/bloqueos")
    public ResponseEntity<?> listarBloqueosEspecialista(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            Map<String, Object> especialista = obtenerEspecialistaPorEmail(principal.getName());
            Integer idEspecialista = toInteger(especialista.get("idEspecialista"));

            return ResponseEntity.ok(jdbcTemplate.queryForList("""
                    SELECT
                        id_bloqueo AS idBloqueo,
                        id_especialista AS idEspecialista,
                        inicio,
                        fin,
                        motivo,
                        fecha_creacion AS fechaCreacion
                    FROM citas_especialista_bloqueos
                    WHERE id_especialista = ?
                    ORDER BY inicio DESC
                    """, idEspecialista));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo cargar la disponibilidad: " + e.getMessage()));
        }
    }

    @PostMapping("/especialista/bloqueos")
    public ResponseEntity<?> crearBloqueoEspecialista(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            Map<String, Object> especialista = obtenerEspecialistaPorEmail(principal.getName());
            Integer idEspecialista = toInteger(especialista.get("idEspecialista"));
            LocalDateTime inicio = toLocalDateTime(body.get("inicio"));
            LocalDateTime fin = toLocalDateTime(body.get("fin"));

            if (inicio == null || fin == null || !fin.isAfter(inicio)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Indica una franja válida"));
            }

            Integer citasSolapadas = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM citas_adopcion
                    WHERE id_especialista = ?
                      AND fecha_cita >= ?
                      AND fecha_cita < ?
                      AND COALESCE(estado, 'PROGRAMADA') <> 'CANCELADA'
                    """, Integer.class, idEspecialista, Timestamp.valueOf(inicio), Timestamp.valueOf(fin));

            if (citasSolapadas != null && citasSolapadas > 0) {
                return ResponseEntity.status(409).body(Map.of(
                        "ok", false,
                        "mensaje", "No puedes bloquear una franja que ya tiene citas reservadas"
                ));
            }

            jdbcTemplate.update("""
                    INSERT INTO citas_especialista_bloqueos (id_especialista, inicio, fin, motivo)
                    VALUES (?, ?, ?, ?)
                    """, idEspecialista, Timestamp.valueOf(inicio), Timestamp.valueOf(fin), toStringOrEmpty(body.get("motivo")));

            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Franja bloqueada correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo guardar la disponibilidad: " + e.getMessage()));
        }
    }


    @DeleteMapping("/especialista/bloqueos/{idBloqueo}")
    public ResponseEntity<?> eliminarBloqueoEspecialista(
            @PathVariable Long idBloqueo,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            Map<String, Object> especialista = obtenerEspecialistaPorEmail(principal.getName());
            Integer idEspecialista = toInteger(especialista.get("idEspecialista"));
            int borrados = jdbcTemplate.update(
                    "DELETE FROM citas_especialista_bloqueos WHERE id_bloqueo = ? AND id_especialista = ?",
                    idBloqueo,
                    idEspecialista
            );
            if (borrados == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Bloqueo no encontrado"));
            }
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Bloqueo eliminado correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo eliminar el bloqueo: " + e.getMessage()));
        }
    }

    @PostMapping("/especialista/bloqueos/desbloquear")
    public ResponseEntity<?> desbloquearFranjaEspecialista(
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "mensaje", "Usuario no autenticado"));
        }

        try {
            Map<String, Object> especialista = obtenerEspecialistaPorEmail(principal.getName());
            Integer idEspecialista = toInteger(especialista.get("idEspecialista"));
            LocalDateTime inicio = toLocalDateTime(body.get("inicio"));
            LocalDateTime fin = toLocalDateTime(body.get("fin"));

            if (inicio == null || fin == null || !fin.isAfter(inicio)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Selecciona una franja bloqueada válida"));
            }

            Integer citasSolapadas = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM citas_adopcion
                    WHERE id_especialista = ?
                      AND fecha_cita >= ?
                      AND fecha_cita < ?
                      AND COALESCE(estado, 'PROGRAMADA') <> 'CANCELADA'
                    """, Integer.class, idEspecialista, Timestamp.valueOf(inicio), Timestamp.valueOf(fin));

            if (citasSolapadas != null && citasSolapadas > 0) {
                return ResponseEntity.status(409).body(Map.of("ok", false, "mensaje", "No se puede desbloquear una reserva. Cancela la cita con motivo si necesitas liberar esa hora."));
            }

            int borrados = jdbcTemplate.update("""
                    DELETE FROM citas_especialista_bloqueos
                    WHERE id_especialista = ?
                      AND inicio < ?
                      AND fin > ?
                    """, idEspecialista, Timestamp.valueOf(fin), Timestamp.valueOf(inicio));

            if (borrados == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "No hay ningún bloqueo en esa franja"));
            }

            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Franja desbloqueada correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo desbloquear la franja: " + e.getMessage()));
        }
    }

    private List<Map<String, Object>> generarAgendaDosSemanas(Integer idEspecialista, LocalDate desde, boolean publico) {
        String[] horas = {"09:00", "10:00", "11:00", "12:00", "16:00", "17:00", "18:00"};
        List<Map<String, Object>> dias = new ArrayList<>();

        for (int i = 0; i < 14; i++) {
            LocalDate dia = desde.plusDays(i);
            List<Map<String, Object>> slots = new ArrayList<>();

            for (String hora : horas) {
                LocalDateTime inicio = LocalDateTime.of(dia, LocalTime.parse(hora));
                LocalDateTime fin = inicio.plusHours(1);
                Map<String, Object> slot = new LinkedHashMap<>();
                slot.put("inicio", inicio.toString());
                slot.put("fin", fin.toString());
                slot.put("hora", hora);
                slot.put("estado", "LIBRE");
                slot.put("disponible", true);

                List<Map<String, Object>> citasSlot = jdbcTemplate.queryForList("""
                        SELECT c.id_cita AS idCita, COALESCE(ud.nombre, u.nombre, 'Cliente') AS nombreUsuario,
                               c.nombre_mascota AS nombreMascota, c.motivo_consulta AS motivoConsulta
                        FROM citas_adopcion c
                        LEFT JOIN solicitudes_adopcion s ON s.id_solicitud = c.id_solicitud
                        LEFT JOIN usuarios u ON u.id_usuario = s.id_usuario
                        LEFT JOIN usuarios ud ON ud.id_usuario = c.id_usuario_directo
                        WHERE c.id_especialista = ?
                          AND c.fecha_cita = ?
                          AND COALESCE(c.estado, 'PROGRAMADA') <> 'CANCELADA'
                        LIMIT 1
                        """, idEspecialista, Timestamp.valueOf(inicio));

                if (!citasSlot.isEmpty()) {
                    Map<String, Object> cita = citasSlot.get(0);
                    slot.put("estado", "RESERVADA");
                    slot.put("disponible", false);
                    if (!publico) {
                        slot.put("idCita", cita.get("idCita"));
                        slot.put("cliente", cita.get("nombreUsuario"));
                        slot.put("mascota", cita.get("nombreMascota"));
                        slot.put("motivo", cita.get("motivoConsulta"));
                    }
                } else {
                    Map<String, Object> bloqueo = obtenerBloqueoSolapado(idEspecialista, inicio, fin);
                    if (bloqueo != null) {
                        slot.put("estado", "BLOQUEADA");
                        slot.put("disponible", false);
                        if (!publico) {
                            slot.put("idBloqueo", bloqueo.get("idBloqueo"));
                            slot.put("motivo", bloqueo.get("motivo"));
                        }
                    }
                }

                slots.add(slot);
            }

            Map<String, Object> diaMap = new LinkedHashMap<>();
            diaMap.put("fecha", dia.toString());
            diaMap.put("titulo", dia.format(DateTimeFormatter.ofPattern("EEE dd/MM")));
            diaMap.put("slots", slots);
            diaMap.put("disponibles", slots.stream().filter(s -> Boolean.TRUE.equals(s.get("disponible"))).count());
            dias.add(diaMap);
        }

        return dias;
    }

    private boolean esFranjaReservable(Integer idEspecialista, LocalDateTime inicio) {
        LocalDateTime fin = inicio.plusHours(1);
        Integer citas = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM citas_adopcion
                WHERE id_especialista = ?
                  AND fecha_cita = ?
                  AND COALESCE(estado, 'PROGRAMADA') <> 'CANCELADA'
                """, Integer.class, idEspecialista, Timestamp.valueOf(inicio));

        return (citas == null || citas == 0) && !existeBloqueo(idEspecialista, inicio, fin);
    }

    private Map<String, Object> obtenerBloqueoSolapado(Integer idEspecialista, LocalDateTime inicio, LocalDateTime fin) {
        List<Map<String, Object>> bloqueos = jdbcTemplate.queryForList("""
                SELECT id_bloqueo AS idBloqueo, inicio, fin, motivo
                FROM citas_especialista_bloqueos
                WHERE id_especialista = ?
                  AND inicio < ?
                  AND fin > ?
                ORDER BY inicio ASC
                LIMIT 1
                """, idEspecialista, Timestamp.valueOf(fin), Timestamp.valueOf(inicio));
        return bloqueos.isEmpty() ? null : bloqueos.get(0);
    }

    private boolean existeBloqueo(Integer idEspecialista, LocalDateTime inicio, LocalDateTime fin) {
        Integer bloqueos = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM citas_especialista_bloqueos
                WHERE id_especialista = ?
                  AND inicio < ?
                  AND fin > ?
                """, Integer.class, idEspecialista, Timestamp.valueOf(fin), Timestamp.valueOf(inicio));
        return bloqueos != null && bloqueos > 0;
    }

    private Map<String, Object> obtenerDatosUsuario(Integer idUsuario) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT id_usuario AS idUsuario, nombre AS nombreUsuario, email AS emailUsuario, telefono AS telefonoUsuario
                FROM usuarios
                WHERE id_usuario = ?
                LIMIT 1
                """, idUsuario);
        if (usuarios.isEmpty()) {
            throw new RuntimeException("Usuario no encontrado");
        }
        return usuarios.get(0);
    }

    private ResultadoEmail enviarEmailCitaVeterinariaConPdf(
            Map<String, Object> usuario,
            Map<String, Object> especialista,
            Integer idCita,
            LocalDateTime fechaCita,
            String nombreMascota,
            String especieMascota,
            String motivoConsulta,
            String sintomas,
            String lugar
    ) {
        try {
            String email = String.valueOf(usuario.get("emailUsuario"));
            String nombreUsuario = String.valueOf(usuario.get("nombreUsuario"));
            String nombreEspecialista = String.valueOf(especialista.get("nombre"));
            String fechaBonita = fechaCita.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            byte[] pdf = CitaPdfGenerator.generarReserva(
                    idCita,
                    nombreUsuario,
                    toStringOrEmpty(usuario.get("emailUsuario")),
                    nombreMascota,
                    especieMascota,
                    nombreEspecialista,
                    fechaBonita,
                    lugar,
                    motivoConsulta,
                    sintomas
            );
            emailService.enviarPdfCitaVeterinaria(email, nombreUsuario, nombreMascota, nombreEspecialista, fechaBonita, motivoConsulta, pdf);
            return new ResultadoEmail(true, null);
        } catch (Exception e) {
            return new ResultadoEmail(false, e.getMessage());
        }
    }

    private byte[] generarPdfResguardoCita(
            Integer idCita,
            String nombreUsuario,
            String nombreEspecialista,
            String fechaBonita,
            String nombreMascota,
            String especieMascota,
            String motivoConsulta,
            String sintomas,
            String lugar
    ) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter.getInstance(document, baos);
            document.open();
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            document.add(new Paragraph("Resguardo de cita veterinaria", titulo));
            document.add(new Paragraph("AdoptaUnCompañero"));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Nº de cita: " + idCita, negrita));
            document.add(new Paragraph("Cliente: " + valor(nombreUsuario, "Usuario/a")));
            document.add(new Paragraph("Profesional: " + valor(nombreEspecialista, "Especialista")));
            document.add(new Paragraph("Fecha y hora: " + valor(fechaBonita, "Sin fecha")));
            document.add(new Paragraph("Lugar: " + valor(lugar, "Centro veterinario colaborador")));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Mascota", negrita));
            document.add(new Paragraph("Nombre: " + valor(nombreMascota, "Mascota")));
            document.add(new Paragraph("Especie: " + valor(especieMascota, "No indicada")));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Motivo", negrita));
            document.add(new Paragraph(valor(motivoConsulta, "Sin motivo")));
            if (sintomas != null && !sintomas.isBlank()) {
                document.add(new Paragraph(" "));
                document.add(new Paragraph("Síntomas / explicación", negrita));
                document.add(new Paragraph(sintomas));
            }
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Documento generado automáticamente como resguardo de la reserva."));
            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generando PDF de cita", e);
        }
    }

    private String sqlBaseCitas() {
        return """
                SELECT
                    c.id_cita AS idCita,
                    c.id_solicitud AS idSolicitud,
                    c.fecha_cita AS fechaCita,
                    c.lugar AS lugar,
                    c.observaciones AS observaciones,
                    COALESCE(c.estado, 'PROGRAMADA') AS estado,
                    COALESCE(c.tipo_cita, 'ADOPCION') AS tipoCita,
                    c.id_usuario_directo AS idUsuarioDirecto,
                    c.id_especialista AS idEspecialista,
                    c.nombre_mascota AS nombreMascota,
                    c.especie_mascota AS especieMascota,
                    c.edad_mascota AS edadMascota,
                    c.sexo_mascota AS sexoMascota,
                    c.peso_mascota AS pesoMascota,
                    c.motivo_consulta AS motivoConsulta,
                    c.sintomas AS sintomas,
                    c.historial_medico AS historialMedico,
                    c.preferencia_horaria AS preferenciaHoraria,
                    c.motivo_cancelacion AS motivoCancelacion,
                    c.cancelada_por AS canceladaPor,
                    c.fecha_cancelacion AS fechaCancelacion,

                    COALESCE(ud.id_usuario, u.id_usuario) AS idUsuario,
                    COALESCE(ud.nombre, u.nombre) AS nombreUsuario,
                    COALESCE(ud.email, u.email) AS emailUsuario,
                    COALESCE(ud.telefono, u.telefono) AS telefonoUsuario,

                    a.id_animal AS idAnimal,
                    a.nombre AS nombreAnimal,

                    esp.nombre AS nombreEspecialista,
                    esp.especialidad AS especialidad,
                    esp.tipo AS tipoEspecialista,
                    esp.email AS emailEspecialista,
                    esp.telefono AS telefonoEspecialista,
                    esp.id_usuario AS idUsuarioEspecialista,

                    e.nombre AS estadoSolicitud

                FROM citas_adopcion c
                LEFT JOIN solicitudes_adopcion s ON s.id_solicitud = c.id_solicitud
                LEFT JOIN usuarios u ON u.id_usuario = s.id_usuario
                LEFT JOIN usuarios ud ON ud.id_usuario = c.id_usuario_directo
                LEFT JOIN animales a ON a.id_animal = s.id_animal
                LEFT JOIN estados_solicitud e ON e.id_estado = s.id_estado
                LEFT JOIN especialistas_cita esp ON esp.id_especialista = c.id_especialista
                """;
    }

    private List<Map<String, Object>> listarCitas(Integer idUsuario, boolean soloUsuario) {
        if (soloUsuario) {
            return jdbcTemplate.queryForList(sqlBaseCitas() + """
                    WHERE COALESCE(c.id_usuario_directo, s.id_usuario) = ?
                    ORDER BY c.fecha_cita DESC, c.id_cita DESC
                    """, idUsuario);
        }

        return jdbcTemplate.queryForList(sqlBaseCitas() + """
                ORDER BY c.fecha_cita DESC, c.id_cita DESC
                """);
    }

    private Integer obtenerIdUsuario(String email) {
        List<Map<String, Object>> usuarios = jdbcTemplate.queryForList("""
                SELECT id_usuario AS idUsuario
                FROM usuarios
                WHERE email = ?
                """, email);

        if (usuarios.isEmpty()) {
            throw new RuntimeException("Usuario no encontrado: " + email);
        }

        return toInteger(usuarios.get(0).get("idUsuario"));
    }


    private Map<String, Object> obtenerEspecialistaPorEmail(String email) {
        List<Map<String, Object>> especialistas = jdbcTemplate.queryForList("""
                SELECT
                    id_especialista AS idEspecialista,
                    nombre,
                    especialidad,
                    tipo,
                    email,
                    telefono
                FROM especialistas_cita
                WHERE LOWER(email) = LOWER(?)
                   OR id_usuario = (SELECT id_usuario FROM usuarios WHERE LOWER(email) = LOWER(?) LIMIT 1)
                LIMIT 1
                """, email, email);

        if (especialistas.isEmpty()) {
            throw new RuntimeException("No tienes perfil de especialista asociado");
        }

        return especialistas.get(0);
    }

    private String normalizarEstadoCita(String estado) {
        String e = estado == null ? "" : estado.trim().toUpperCase();
        if (e.equals("PROGRAMADA") || e.equals("COMPLETADA") || e.equals("CANCELADA") || e.equals("SOLICITADA")) {
            return e;
        }
        return "PROGRAMADA";
    }

    private Map<String, Object> obtenerEspecialista(Integer idEspecialista) {
        List<Map<String, Object>> especialistas = jdbcTemplate.queryForList("""
                SELECT
                    id_especialista AS idEspecialista,
                    nombre,
                    especialidad,
                    tipo,
                    email,
                    telefono,
                    descripcion
                FROM especialistas_cita
                WHERE id_especialista = ? AND activo = 1 AND visible = 1
                """, idEspecialista);

        if (especialistas.isEmpty()) {
            throw new RuntimeException("El especialista indicado no está disponible para nuevas citas");
        }

        return especialistas.get(0);
    }

    private Map<String, Object> obtenerDatosSolicitud(Integer idSolicitud) {
        List<Map<String, Object>> datos = jdbcTemplate.queryForList("""
                SELECT
                    s.id_solicitud AS idSolicitud,
                    u.id_usuario AS idUsuario,
                    u.nombre AS nombreUsuario,
                    u.email AS emailUsuario,
                    a.nombre AS nombreAnimal
                FROM solicitudes_adopcion s
                JOIN usuarios u ON u.id_usuario = s.id_usuario
                JOIN animales a ON a.id_animal = s.id_animal
                WHERE s.id_solicitud = ?
                """, idSolicitud);

        if (datos.isEmpty()) {
            throw new RuntimeException("La solicitud indicada no existe");
        }

        return datos.get(0);
    }

    private ResultadoEmail enviarEmailCita(
            Integer idCita,
            Map<String, Object> datosSolicitud,
            LocalDateTime fechaCita,
            String lugar,
            String observaciones
    ) {
        try {
            String emailUsuario = String.valueOf(datosSolicitud.get("emailUsuario"));
            String nombreUsuario = String.valueOf(datosSolicitud.get("nombreUsuario"));
            String nombreAnimal = String.valueOf(datosSolicitud.get("nombreAnimal"));
            String fechaBonita = fechaCita.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            String observacionesCompletas = """
                    Lugar: %s

                    Observaciones:
                    %s
                    """.formatted(
                    lugar == null || lugar.isBlank() ? "Refugio central" : lugar,
                    observaciones == null || observaciones.isBlank() ? "Sin observaciones" : observaciones
            );

            byte[] pdf = CitaPdfGenerator.generarReserva(
                    idCita,
                    nombreUsuario,
                    emailUsuario,
                    nombreAnimal,
                    "Adopción",
                    "Equipo de adopciones",
                    fechaBonita,
                    lugar == null || lugar.isBlank() ? "Refugio central" : lugar,
                    "Cita del proceso de adopción",
                    observacionesCompletas
            );

            emailService.enviarPdfCitaVeterinaria(
                    emailUsuario,
                    nombreUsuario,
                    nombreAnimal,
                    "Equipo de adopciones",
                    fechaBonita,
                    "Cita del proceso de adopción",
                    pdf
            );

            return new ResultadoEmail(true, null);

        } catch (Exception e) {
            return new ResultadoEmail(false, e.getMessage());
        }
    }

    private void registrarNotificacionCliente(
            Integer idUsuario,
            Integer idCita,
            LocalDateTime fechaCita,
            String nombreMascota,
            String nombreEspecialista,
            String motivo
    ) {
        try {
            String fechaBonita = fechaCita.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            String mensaje = """
                    Hemos recibido tu solicitud de cita veterinaria.

                    Mascota: %s
                    Especialista: %s
                    Fecha solicitada: %s
                    Motivo: %s
                    """.formatted(nombreMascota, nombreEspecialista, fechaBonita, motivo);

            jdbcTemplate.update("""
                    INSERT INTO notificaciones
                    (id_usuario, id_solicitud, tipo, asunto, mensaje, enviado, fecha_envio, canal, prioridad, leida)
                    VALUES (?, NULL, 'SISTEMA', ?, ?, 1, NOW(), 'APP', 'NORMAL', 0)
                    """,
                    idUsuario,
                    "Solicitud de cita veterinaria recibida",
                    mensaje
            );
        } catch (Exception ignored) {
        }
    }

    private void registrarNotificacionCita(
            Map<String, Object> datosSolicitud,
            Integer idSolicitud,
            LocalDateTime fechaCita,
            String lugar,
            String observaciones,
            boolean enviado
    ) {
        try {
            Integer idUsuario = toInteger(datosSolicitud.get("idUsuario"));
            String nombreAnimal = String.valueOf(datosSolicitud.get("nombreAnimal"));
            String fechaBonita = fechaCita.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            String mensaje = """
                    Se ha programado una cita para tu proceso de adopción de %s.

                    Fecha: %s
                    Lugar: %s

                    Observaciones:
                    %s
                    """.formatted(
                    nombreAnimal,
                    fechaBonita,
                    lugar == null || lugar.isBlank() ? "Refugio central" : lugar,
                    observaciones == null || observaciones.isBlank() ? "Sin observaciones" : observaciones
            );

            jdbcTemplate.update("""
                    INSERT INTO notificaciones
                    (id_usuario, id_solicitud, tipo, asunto, mensaje, enviado, fecha_envio, canal, prioridad, leida)
                    VALUES (?, ?, 'EMAIL', ?, ?, ?, NOW(), 'EMAIL', 'NORMAL', 0)
                    """,
                    idUsuario,
                    idSolicitud,
                    "Cita programada para tu adopción",
                    mensaje,
                    enviado ? 1 : 0
            );

        } catch (Exception ignored) {
        }
    }

    private void notificarCancelacionClienteAEspecialista(Map<String, Object> cita, String motivo) {
        try {
            String fechaBonita = toLocalDateTime(cita.get("fechaCita")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            String asunto = "Cita cancelada por el cliente";
            String mensaje = """
                    El cliente ha cancelado una cita.

                    Cliente: %s
                    Email: %s
                    Mascota: %s
                    Fecha: %s
                    Motivo indicado por el cliente:
                    %s
                    """.formatted(
                    valor(cita.get("nombreUsuario"), "Cliente"),
                    valor(cita.get("emailUsuario"), "Sin email"),
                    valor(cita.get("nombreMascota"), "Mascota"),
                    fechaBonita,
                    motivo
            );

            Integer idUsuarioEspecialista = toInteger(cita.get("idUsuarioEspecialista"));
            if (idUsuarioEspecialista != null) {
                jdbcTemplate.update("""
                        INSERT INTO notificaciones
                        (id_usuario, id_solicitud, tipo, asunto, mensaje, enviado, fecha_envio, canal, prioridad, leida)
                        VALUES (?, NULL, 'SISTEMA', ?, ?, 1, NOW(), 'APP', 'ALTA', 0)
                        """, idUsuarioEspecialista, asunto, mensaje);
            }

            byte[] pdfCancelacion = CitaPdfGenerator.generarCancelacion(
                    toInteger(cita.get("idCita")),
                    valor(cita.get("nombreUsuario"), "Cliente"),
                    valor(cita.get("emailUsuario"), "Sin email"),
                    valor(cita.get("nombreMascota"), "Mascota"),
                    valor(cita.get("especieMascota"), "No indicada"),
                    valor(cita.get("nombreEspecialista"), "Especialista"),
                    fechaBonita,
                    valor(cita.get("lugar"), "Centro veterinario colaborador"),
                    "Cliente",
                    motivo
            );

            String emailEspecialista = toStringOrEmpty(cita.get("emailEspecialista"));
            if (!emailEspecialista.isBlank()) {
                emailService.enviarPdfCancelacionCitaVeterinaria(
                        emailEspecialista,
                        valor(cita.get("nombreEspecialista"), "Especialista"),
                        valor(cita.get("nombreMascota"), "Mascota"),
                        valor(cita.get("nombreEspecialista"), "Especialista"),
                        fechaBonita,
                        motivo,
                        pdfCancelacion
                );
            }

            String emailUsuario = toStringOrEmpty(cita.get("emailUsuario"));
            if (!emailUsuario.isBlank()) {
                emailService.enviarPdfCancelacionCitaVeterinaria(
                        emailUsuario,
                        valor(cita.get("nombreUsuario"), "Cliente"),
                        valor(cita.get("nombreMascota"), "Mascota"),
                        valor(cita.get("nombreEspecialista"), "Especialista"),
                        fechaBonita,
                        motivo,
                        pdfCancelacion
                );
            }
        } catch (Exception ignored) {
        }
    }

    private void notificarCancelacionEspecialistaACliente(Map<String, Object> cita, String motivo) {
        try {
            String fechaBonita = toLocalDateTime(cita.get("fechaCita")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            String asunto = "Tu cita ha sido cancelada";
            String mensaje = """
                    Tu veterinario/especialista ha cancelado una cita.

                    Profesional: %s
                    Mascota: %s
                    Fecha: %s
                    Motivo indicado por el profesional:
                    %s

                    La franja queda liberada y puedes reservar otra hora disponible desde tu área personal.
                    """.formatted(
                    valor(cita.get("nombreEspecialista"), "Especialista"),
                    valor(cita.get("nombreMascota"), "Mascota"),
                    fechaBonita,
                    motivo
            );

            Integer idUsuario = toInteger(cita.get("idUsuario"));
            if (idUsuario != null) {
                jdbcTemplate.update("""
                        INSERT INTO notificaciones
                        (id_usuario, id_solicitud, tipo, asunto, mensaje, enviado, fecha_envio, canal, prioridad, leida)
                        VALUES (?, NULL, 'SISTEMA', ?, ?, 1, NOW(), 'APP', 'ALTA', 0)
                        """, idUsuario, asunto, mensaje);
            }

            byte[] pdfCancelacion = CitaPdfGenerator.generarCancelacion(
                    toInteger(cita.get("idCita")),
                    valor(cita.get("nombreUsuario"), "Cliente"),
                    valor(cita.get("emailUsuario"), "Sin email"),
                    valor(cita.get("nombreMascota"), "Mascota"),
                    valor(cita.get("especieMascota"), "No indicada"),
                    valor(cita.get("nombreEspecialista"), "Especialista"),
                    fechaBonita,
                    valor(cita.get("lugar"), "Centro veterinario colaborador"),
                    "Profesional",
                    motivo
            );

            String emailUsuario = toStringOrEmpty(cita.get("emailUsuario"));
            if (!emailUsuario.isBlank()) {
                emailService.enviarPdfCancelacionCitaVeterinaria(
                        emailUsuario,
                        valor(cita.get("nombreUsuario"), "Cliente"),
                        valor(cita.get("nombreMascota"), "Mascota"),
                        valor(cita.get("nombreEspecialista"), "Especialista"),
                        fechaBonita,
                        motivo,
                        pdfCancelacion
                );
            }

            String emailEspecialista = toStringOrEmpty(cita.get("emailEspecialista"));
            if (!emailEspecialista.isBlank()) {
                emailService.enviarPdfCancelacionCitaVeterinaria(
                        emailEspecialista,
                        valor(cita.get("nombreEspecialista"), "Especialista"),
                        valor(cita.get("nombreMascota"), "Mascota"),
                        valor(cita.get("nombreEspecialista"), "Especialista"),
                        fechaBonita,
                        motivo,
                        pdfCancelacion
                );
            }
        } catch (Exception ignored) {
        }
    }

    private String normalizarNumeroOpcional(Object valor) {
        String texto = toStringOrEmpty(valor).replace(',', '.').trim();
        if (texto.isBlank()) return "";
        String limpio = texto.replaceAll("[^0-9.]", "");
        int primeraComa = limpio.indexOf('.');
        if (primeraComa >= 0) {
            limpio = limpio.substring(0, primeraComa + 1) + limpio.substring(primeraComa + 1).replace(".", "");
        }
        return limpio;
    }

    private boolean esNumeroOpcional(String valor) {
        String texto = toStringOrEmpty(valor).replace(',', '.').trim();
        return texto.isBlank() || texto.matches("^[0-9]+(\\.[0-9]+)?$");
    }

    private Integer toInteger(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Integer) return (Integer) valor;
        if (valor instanceof Number) return ((Number) valor).intValue();
        String texto = valor.toString().trim();
        if (texto.isEmpty() || "null".equalsIgnoreCase(texto)) return null;
        return Integer.parseInt(texto);
    }

    private String toStringOrEmpty(Object valor) {
        if (valor == null) return "";
        return valor.toString().trim();
    }

    private String valor(Object valor, String defecto) {
        String texto = toStringOrEmpty(valor);
        return texto.isBlank() ? defecto : texto;
    }

    private String normalizarEstado(Object valor) {
        String estado = toStringOrEmpty(valor).toUpperCase();
        if (estado.isBlank()) return "PROGRAMADA";
        return estado;
    }

    private LocalDateTime toLocalDateTime(Object valor) {
        if (valor == null) return null;
        if (valor instanceof LocalDateTime) return (LocalDateTime) valor;
        if (valor instanceof Timestamp) return ((Timestamp) valor).toLocalDateTime();
        String texto = valor.toString().trim();
        if (texto.isEmpty() || "null".equalsIgnoreCase(texto)) return null;
        texto = texto.replace(' ', 'T');
        if (texto.endsWith(".0")) texto = texto.substring(0, texto.length() - 2);
        if (texto.length() == 16) texto = texto + ":00";
        return LocalDateTime.parse(texto);
    }

    private record ResultadoEmail(boolean enviado, String error) {
    }
}
