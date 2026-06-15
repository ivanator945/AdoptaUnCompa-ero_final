package com.daw.adoptauncompanero.controladores.rest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;

@RestController
@RequestMapping("/api/especialistas")
@CrossOrigin(origins = "http://localhost:5173")
public class EspecialistasRestController {

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public EspecialistasRestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void prepararEspecialistas() {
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

        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN imagen VARCHAR(500) NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN resumen VARCHAR(500) NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN historia TEXT NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN experiencia VARCHAR(190) NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN formacion TEXT NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN horario VARCHAR(190) NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN servicios TEXT NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN visible TINYINT(1) NOT NULL DEFAULT 1");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN orden INT NOT NULL DEFAULT 0");

        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM especialistas_cita",
                Integer.class
        );

        if (total == null || total == 0) {
            jdbcTemplate.update("""
                    INSERT INTO especialistas_cita
                    (nombre, especialidad, tipo, email, telefono, descripcion, resumen, historia, experiencia, formacion, horario, servicios, activo, visible, orden, imagen)
                    VALUES
                    (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, 1, ?),
                    (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, 2, ?),
                    (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, 3, ?),
                    (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, 4, ?)
                    """,
                    "Dra. Laura Martín", "Veterinaria general", "VETERINARIO", "veterinaria@adopta.com", "+34 600 111 222",
                    "Revisiones generales, vacunas, prevención y orientación clínica básica.",
                    "Veterinaria general especializada en prevención, revisiones y cuidado integral de perros y gatos.",
                    "Laura lleva años colaborando con refugios y familias adoptantes. Su trabajo se centra en prevenir problemas de salud, acompañar las primeras etapas de adopción y resolver dudas habituales sobre vacunas, desparasitación y cuidados diarios.",
                    "Más de 8 años de experiencia", "Licenciada en Veterinaria. Formación continua en medicina preventiva y bienestar animal.", "Lunes a viernes · Mañanas y tardes", "Revisiones generales\nVacunación\nPrevención\nCuidados básicos", "https://images.unsplash.com/photo-1559839734-2b71ea197ec2?auto=format&fit=crop&w=900&q=80",

                    "Dr. Sergio Pérez", "Etología y comportamiento", "ESPECIALISTA", "etologia@adopta.com", "+34 600 333 444",
                    "Especialista en conducta, adaptación al hogar, ansiedad y socialización.",
                    "Especialista en comportamiento animal y adaptación de mascotas adoptadas a nuevos hogares.",
                    "Sergio ayuda a familias que necesitan entender mejor la conducta de su mascota. Trabaja casos de miedo, ansiedad por separación, convivencia con otros animales y adaptación tras una adopción.",
                    "Más de 10 años de experiencia", "Máster en Etología Clínica y modificación de conducta canina y felina.", "Martes y jueves · Tardes", "Conducta\nAnsiedad\nSocialización\nAdaptación post-adopción", "https://images.unsplash.com/photo-1628009368231-7bb7cfcb0def?auto=format&fit=crop&w=900&q=80",

                    "Dra. Ana Ruiz", "Nutrición animal", "ESPECIALISTA", "nutricion@adopta.com", "+34 600 555 666",
                    "Asesoramiento sobre alimentación, peso, dietas y cuidados nutricionales.",
                    "Especialista en nutrición para mascotas con necesidades alimentarias especiales.",
                    "Ana acompaña a familias que quieren mejorar la alimentación de sus animales. Trabaja planes nutricionales, control de peso, cambios de dieta y recomendaciones adaptadas a edad, especie y estado de salud.",
                    "Más de 7 años de experiencia", "Formación avanzada en nutrición clínica veterinaria.", "Lunes y miércoles · Tardes", "Nutrición\nControl de peso\nDietas especiales\nAsesoramiento alimentario", "https://images.unsplash.com/photo-1605684954998-685c79d6a018?auto=format&fit=crop&w=900&q=80",

                    "Dra. Marta Gómez", "Veterinaria felina", "VETERINARIO", "felina@adopta.com", "+34 600 777 888",
                    "Atención especializada para gatos, revisiones y cuidados preventivos.",
                    "Veterinaria especializada en salud felina, prevención y manejo respetuoso de gatos.",
                    "Marta trabaja especialmente con gatos y familias que necesitan orientación sobre salud felina, manejo del estrés, cuidados preventivos y adaptación al hogar.",
                    "Más de 9 años de experiencia", "Especialización en medicina felina y bienestar animal.", "Viernes · Mañanas", "Medicina felina\nPrevención\nAdaptación de gatos\nRevisiones", "https://images.unsplash.com/photo-1576091160550-2173dba999ef?auto=format&fit=crop&w=900&q=80"
            );
        }
    }

    private void ejecutarSeguro(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception ignored) {
            // La columna o tabla ya existe. No se interrumpe el arranque.
        }
    }

    // =====================================================
    // PUBLICO
    // =====================================================

    @GetMapping
    public ResponseEntity<?> listarPublicos() {
        try {
            return ResponseEntity.ok(jdbcTemplate.queryForList(sqlEspecialistas() + """
                    WHERE activo = 1 AND visible = 1
                    ORDER BY orden ASC, tipo ASC, especialidad ASC, nombre ASC
                    """));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando especialistas: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPublico(@PathVariable Integer id) {
        try {
            List<Map<String, Object>> datos = jdbcTemplate.queryForList(sqlEspecialistas() + """
                    WHERE id_especialista = ? AND activo = 1 AND visible = 1
                    """, id);

            if (datos.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Especialista no encontrado"
                ));
            }

            return ResponseEntity.ok(datos.get(0));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error obteniendo especialista: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // ADMIN
    // =====================================================

    @GetMapping("/admin")
    public ResponseEntity<?> listarAdmin() {
        try {
            return ResponseEntity.ok(jdbcTemplate.queryForList(sqlEspecialistas() + """
                    ORDER BY orden ASC, activo DESC, visible DESC, tipo ASC, especialidad ASC, nombre ASC
                    """));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando especialistas admin: " + e.getMessage()
            ));
        }
    }

    @PostMapping("/admin")
    public ResponseEntity<?> crear(@RequestBody Map<String, Object> body) {
        try {
            String nombre = texto(body.get("nombre"));
            String especialidad = texto(body.get("especialidad"));
            String tipo = normalizarTipo(body.get("tipo"));

            if (nombre.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre es obligatorio"));
            }

            if (especialidad.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La especialidad es obligatoria"));
            }

            jdbcTemplate.update("""
                    INSERT INTO especialistas_cita
                    (nombre, especialidad, tipo, email, telefono, descripcion, imagen, resumen, historia, experiencia, formacion, horario, servicios, activo, visible, orden)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    nombre,
                    especialidad,
                    tipo,
                    texto(body.get("email")),
                    texto(body.get("telefono")),
                    texto(body.get("descripcion")),
                    texto(body.get("imagen")),
                    texto(body.get("resumen")),
                    texto(body.get("historia")),
                    texto(body.get("experiencia")),
                    texto(body.get("formacion")),
                    texto(body.get("horario")),
                    texto(body.get("servicios")),
                    toBoolean(body.get("activo"), true) ? 1 : 0,
                    toBoolean(body.get("visible"), true) ? 1 : 0,
                    toInteger(body.get("orden"), 0)
            );

            Integer id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Especialista creado correctamente",
                    "idEspecialista", id == null ? 0 : id
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error creando especialista: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/admin/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        try {
            Integer existe = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM especialistas_cita WHERE id_especialista = ?",
                    Integer.class,
                    id
            );

            if (existe == null || existe == 0) {
                return ResponseEntity.status(404).body(Map.of("ok", false, "mensaje", "Especialista no encontrado"));
            }

            String nombre = texto(body.get("nombre"));
            String especialidad = texto(body.get("especialidad"));
            String tipo = normalizarTipo(body.get("tipo"));

            if (nombre.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre es obligatorio"));
            }

            if (especialidad.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La especialidad es obligatoria"));
            }

            jdbcTemplate.update("""
                    UPDATE especialistas_cita
                    SET
                        nombre = ?,
                        especialidad = ?,
                        tipo = ?,
                        email = ?,
                        telefono = ?,
                        descripcion = ?,
                        imagen = ?,
                        resumen = ?,
                        historia = ?,
                        experiencia = ?,
                        formacion = ?,
                        horario = ?,
                        servicios = ?,
                        activo = ?,
                        visible = ?,
                        orden = ?
                    WHERE id_especialista = ?
                    """,
                    nombre,
                    especialidad,
                    tipo,
                    texto(body.get("email")),
                    texto(body.get("telefono")),
                    texto(body.get("descripcion")),
                    texto(body.get("imagen")),
                    texto(body.get("resumen")),
                    texto(body.get("historia")),
                    texto(body.get("experiencia")),
                    texto(body.get("formacion")),
                    texto(body.get("horario")),
                    texto(body.get("servicios")),
                    toBoolean(body.get("activo"), true) ? 1 : 0,
                    toBoolean(body.get("visible"), true) ? 1 : 0,
                    toInteger(body.get("orden"), 0),
                    id
            );

            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Especialista actualizado correctamente", "idEspecialista", id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error actualizando especialista: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/admin/{id}/visible")
    public ResponseEntity<?> cambiarVisible(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        try {
            boolean visible = toBoolean(body.get("visible"), true);
            jdbcTemplate.update("UPDATE especialistas_cita SET visible = ? WHERE id_especialista = ?", visible ? 1 : 0, id);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", visible ? "Especialista visible" : "Especialista ocultado"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error cambiando visibilidad: " + e.getMessage()));
        }
    }

    @PutMapping("/admin/{id}/activo")
    public ResponseEntity<?> cambiarActivo(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        try {
            boolean activo = toBoolean(body.get("activo"), true);
            jdbcTemplate.update("UPDATE especialistas_cita SET activo = ? WHERE id_especialista = ?", activo ? 1 : 0, id);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", activo ? "Especialista activo" : "Especialista desactivado"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error cambiando estado: " + e.getMessage()));
        }
    }

    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> borrar(@PathVariable Integer id) {
        try {
            Integer citas = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM citas_adopcion WHERE id_especialista = ?",
                    Integer.class,
                    id
            );

            if (citas != null && citas > 0) {
                jdbcTemplate.update("UPDATE especialistas_cita SET activo = 0, visible = 0 WHERE id_especialista = ?", id);
                return ResponseEntity.ok(Map.of(
                        "ok", true,
                        "mensaje", "El especialista tiene citas asociadas. Se ha desactivado y ocultado en lugar de eliminarlo."
                ));
            }

            jdbcTemplate.update("DELETE FROM especialistas_cita WHERE id_especialista = ?", id);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Especialista eliminado correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error eliminando especialista: " + e.getMessage()));
        }
    }

    @PostMapping("/admin/upload-imagen")
    public ResponseEntity<?> subirImagen(@RequestParam("archivo") MultipartFile archivo) {
        try {
            if (archivo == null || archivo.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Selecciona una imagen"));
            }

            String contentType = archivo.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El archivo debe ser una imagen"));
            }

            if (archivo.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La imagen no puede superar los 5MB"));
            }

            String nombreOriginal = archivo.getOriginalFilename();
            String extension = ".jpg";

            if (nombreOriginal != null && nombreOriginal.contains(".")) {
                extension = nombreOriginal.substring(nombreOriginal.lastIndexOf(".")).toLowerCase();
            }

            if (!extension.equals(".jpg") && !extension.equals(".jpeg") && !extension.equals(".png") && !extension.equals(".webp")) {
                return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Formato no permitido. Usa JPG, PNG o WEBP"));
            }

            Path carpeta = Paths.get(uploadDir, "especialistas")
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(carpeta);

            String nombreArchivo = "especialista-" + UUID.randomUUID() + extension;
            Path destino = carpeta.resolve(nombreArchivo).normalize();
            archivo.transferTo(destino.toFile());

            String url = "http://localhost:8080/uploads/especialistas/" + nombreArchivo;

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Imagen subida correctamente",
                    "url", url,
                    "nombreArchivo", nombreArchivo
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Error subiendo imagen: " + e.getMessage()));
        }
    }

    private String sqlEspecialistas() {
        return """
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
                """;
    }

    private String texto(Object valor) {
        if (valor == null) return "";
        return valor.toString().trim();
    }

    private String normalizarTipo(Object valor) {
        String tipo = texto(valor).toUpperCase();
        if (tipo.isBlank()) return "VETERINARIO";
        if (!tipo.equals("VETERINARIO") && !tipo.equals("ESPECIALISTA")) {
            return "ESPECIALISTA";
        }
        return tipo;
    }

    private Integer toInteger(Object valor, Integer defecto) {
        if (valor == null) return defecto;
        if (valor instanceof Number) return ((Number) valor).intValue();
        String texto = valor.toString().trim();
        if (texto.isBlank()) return defecto;
        try {
            return Integer.parseInt(texto);
        } catch (Exception e) {
            return defecto;
        }
    }

    private Boolean toBoolean(Object valor, Boolean defecto) {
        if (valor == null) return defecto;
        if (valor instanceof Boolean) return (Boolean) valor;
        if (valor instanceof Number) return ((Number) valor).intValue() != 0;
        String texto = valor.toString().trim();
        if (texto.isBlank()) return defecto;
        return Boolean.parseBoolean(texto) || "1".equals(texto) || "SI".equalsIgnoreCase(texto);
    }
}
