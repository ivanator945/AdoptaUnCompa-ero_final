package com.daw.adoptauncompanero.controladores.rest;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.UsuarioDTO;
import com.daw.adoptauncompanero.servicio.interfaces.UsuarioService;

@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "http://localhost:5173")
public class UsuarioRestController {

    private final UsuarioService usuarioService;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public UsuarioRestController(
            UsuarioService usuarioService,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioService = usuarioService;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        asegurarEstructuraEspecialistas();
    }

    @GetMapping
    public List<Map<String, Object>> listarTodos() {
        return jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    u.nombre,
                    u.email,
                    u.telefono,
                    u.direccion,
                    u.fecha_registro AS fechaRegistro,
                    GROUP_CONCAT(r.nombre ORDER BY r.nombre SEPARATOR ',') AS roles,
                    fp.foto_perfil AS fotoPerfil,
                    fp.nombre_publico AS nombrePublico,
                    fp.biografia AS biografia,
                    ec.id_especialista AS idEspecialista,
                    ec.tipo AS tipoEspecialista,
                    ec.especialidad AS especialidad,
                    ec.descripcion AS descripcionEspecialista
                FROM usuarios u
                LEFT JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
                LEFT JOIN roles r ON r.id_rol = ur.id_rol
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                LEFT JOIN especialistas_cita ec ON ec.id_usuario = u.id_usuario
                GROUP BY u.id_usuario, u.nombre, u.email, u.telefono, u.direccion, u.fecha_registro, fp.foto_perfil, fp.nombre_publico, fp.biografia, ec.id_especialista, ec.tipo, ec.especialidad, ec.descripcion
                ORDER BY u.id_usuario ASC
                """);
    }


    @GetMapping("/{id}")
    public ResponseEntity<?> detalle(@PathVariable Integer id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    u.id_usuario AS idUsuario,
                    u.nombre,
                    u.email,
                    u.telefono,
                    u.direccion,
                    u.fecha_registro AS fechaRegistro,
                    GROUP_CONCAT(r.nombre ORDER BY r.nombre SEPARATOR ',') AS roles,
                    fp.foto_perfil AS fotoPerfil,
                    fp.nombre_publico AS nombrePublico,
                    fp.biografia AS biografia,
                    ec.id_especialista AS idEspecialista,
                    ec.tipo AS tipoEspecialista,
                    ec.especialidad AS especialidad,
                    ec.descripcion AS descripcionEspecialista,
                    ec.horario AS horario,
                    ec.servicios AS servicios,
                    ec.activo AS especialistaActivo,
                    ec.visible AS especialistaVisible
                FROM usuarios u
                LEFT JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
                LEFT JOIN roles r ON r.id_rol = ur.id_rol
                LEFT JOIN foro_perfiles fp ON fp.id_usuario = u.id_usuario
                LEFT JOIN especialistas_cita ec ON ec.id_usuario = u.id_usuario
                WHERE u.id_usuario = ?
                GROUP BY u.id_usuario, u.nombre, u.email, u.telefono, u.direccion, u.fecha_registro,
                         fp.foto_perfil, fp.nombre_publico, fp.biografia, ec.id_especialista, ec.tipo,
                         ec.especialidad, ec.descripcion, ec.horario, ec.servicios, ec.activo, ec.visible
                """, id);
        if (rows.isEmpty()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(rows.get(0));
    }

    @PostMapping("/especialistas")
    public ResponseEntity<?> crearEspecialista(@RequestBody Map<String, Object> body) {
        try {
            asegurarEstructuraEspecialistas();
            String nombre = texto(body.get("nombre"));
            String email = texto(body.get("email")).toLowerCase();
            String password = texto(body.get("password"));
            String telefono = texto(body.get("telefono"));
            String direccion = texto(body.get("direccion"));
            String tipo = normalizarTipo(texto(body.get("tipo")));
            String especialidad = texto(body.get("especialidad"));
            String descripcion = texto(body.get("descripcion"));

            if (nombre.isBlank()) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre es obligatorio"));
            if (email.isBlank() || !email.contains("@")) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Email no válido"));
            if (password.length() < 6) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La contraseña debe tener al menos 6 caracteres"));
            if (especialidad.isBlank()) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La especialidad es obligatoria"));

            Integer existe = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM usuarios WHERE LOWER(email) = LOWER(?)", Integer.class, email);
            if (existe != null && existe > 0) return ResponseEntity.status(409).body(Map.of("ok", false, "mensaje", "Ese email ya está registrado"));

            jdbcTemplate.update("""
                    INSERT INTO usuarios (nombre, email, password, telefono, direccion, fecha_registro)
                    VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                    """, nombre, email, passwordEncoder.encode(password), telefono, direccion);
            Integer idUsuario = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
            asignarRolEspecialista(idUsuario);
            guardarPerfilEspecialistaUsuario(idUsuario, nombre, email, telefono, tipo, especialidad, descripcion);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Especialista creado correctamente", "idUsuario", idUsuario));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo crear el especialista: " + e.getMessage()));
        }
    }

    @PutMapping("/especialistas/{id}")
    public ResponseEntity<?> editarEspecialista(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        try {
            asegurarEstructuraEspecialistas();
            if (!esEspecialista(id)) {
                return ResponseEntity.status(403).body(Map.of("ok", false, "mensaje", "Solo se pueden editar usuarios especialistas desde esta opción"));
            }
            String nombre = texto(body.get("nombre"));
            String email = texto(body.get("email")).toLowerCase();
            String password = texto(body.get("password"));
            String telefono = texto(body.get("telefono"));
            String direccion = texto(body.get("direccion"));
            String tipo = normalizarTipo(texto(body.get("tipo")));
            String especialidad = texto(body.get("especialidad"));
            String descripcion = texto(body.get("descripcion"));

            if (nombre.isBlank()) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El nombre es obligatorio"));
            if (email.isBlank() || !email.contains("@")) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Email no válido"));
            if (especialidad.isBlank()) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La especialidad es obligatoria"));

            Integer emailDuplicado = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM usuarios WHERE LOWER(email) = LOWER(?) AND id_usuario <> ?", Integer.class, email, id);
            if (emailDuplicado != null && emailDuplicado > 0) return ResponseEntity.status(409).body(Map.of("ok", false, "mensaje", "Ese email ya está registrado por otro usuario"));

            if (password.isBlank()) {
                jdbcTemplate.update("UPDATE usuarios SET nombre = ?, email = ?, telefono = ?, direccion = ? WHERE id_usuario = ?", nombre, email, telefono, direccion, id);
            } else {
                if (password.length() < 6) return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "La contraseña debe tener al menos 6 caracteres"));
                jdbcTemplate.update("UPDATE usuarios SET nombre = ?, email = ?, telefono = ?, direccion = ?, password = ? WHERE id_usuario = ?", nombre, email, telefono, direccion, passwordEncoder.encode(password), id);
            }
            asignarRolEspecialista(id);
            guardarPerfilEspecialistaUsuario(id, nombre, email, telefono, tipo, especialidad, descripcion);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Especialista actualizado correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "No se pudo actualizar el especialista: " + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> borrar(
            @PathVariable Integer id
    ) {
        Integer res = usuarioService.borrarUsuario(id);

        if (res != null && res > 0) {
            return ResponseEntity.ok().build();
        }

        return ResponseEntity.notFound().build();
    }

    private void asegurarEstructuraEspecialistas() {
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
        ejecutarSeguro("INSERT IGNORE INTO roles (nombre) VALUES ('ESPECIALISTA')");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN id_usuario INT NULL");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN visible TINYINT(1) NOT NULL DEFAULT 1");
        ejecutarSeguro("ALTER TABLE especialistas_cita ADD COLUMN orden INT NOT NULL DEFAULT 0");
    }

    private void asignarRolEspecialista(Integer idUsuario) {
        jdbcTemplate.update("""
                INSERT IGNORE INTO usuario_roles (id_usuario, id_rol)
                SELECT ?, r.id_rol FROM roles r
                WHERE r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA'
                ORDER BY CASE WHEN r.nombre = 'ESPECIALISTA' THEN 0 ELSE 1 END
                LIMIT 1
                """, idUsuario);
    }

    private boolean esEspecialista(Integer idUsuario) {
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM usuario_roles ur
                JOIN roles r ON r.id_rol = ur.id_rol
                WHERE ur.id_usuario = ? AND (r.nombre = 'ESPECIALISTA' OR r.nombre = 'ROLE_ESPECIALISTA')
                """, Integer.class, idUsuario);
        return total != null && total > 0;
    }

    private void guardarPerfilEspecialistaUsuario(Integer idUsuario, String nombre, String email, String telefono, String tipo, String especialidad, String descripcion) {
        Integer existe = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM especialistas_cita WHERE id_usuario = ?", Integer.class, idUsuario);
        if (existe != null && existe > 0) {
            jdbcTemplate.update("""
                    UPDATE especialistas_cita
                    SET nombre = ?, email = ?, telefono = ?, tipo = ?, especialidad = ?, descripcion = ?, activo = 1, visible = 1
                    WHERE id_usuario = ?
                    """, nombre, email, telefono, tipo, especialidad, descripcion, idUsuario);
        } else {
            jdbcTemplate.update("""
                    INSERT INTO especialistas_cita
                    (id_usuario, nombre, email, telefono, tipo, especialidad, descripcion, activo, visible, orden)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 1, 1, 0)
                    """, idUsuario, nombre, email, telefono, tipo, especialidad, descripcion);
        }
    }

    private String normalizarTipo(String tipo) {
        String t = texto(tipo).toUpperCase();
        return t.equals("ESPECIALISTA") ? "ESPECIALISTA" : "VETERINARIO";
    }

    private String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor).trim();
    }

    private void ejecutarSeguro(String sql) {
        try { jdbcTemplate.execute(sql); } catch (Exception ignored) {}
    }

}
