package com.daw.adoptauncompanero.controladores.rest;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daw.adoptauncompanero.servicio.interfaces.UsuarioService;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class RegistroRestController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
            Pattern.CASE_INSENSITIVE
    );

    private final UsuarioService usuarioService;

    public RegistroRestController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody Map<String, Object> body) {
        try {
            String nombre = texto(body.get("nombre"));
            String email = texto(body.get("email")).toLowerCase();
            String password = texto(body.get("password"));
            String telefono = texto(body.get("telefono"));
            String direccion = texto(body.get("direccion"));

            Map<String, Object> errores = new HashMap<>();

            if (nombre.isBlank() || nombre.length() < 2) {
                errores.put("nombre", "El nombre es obligatorio");
            }

            if (email.isBlank() || !EMAIL_PATTERN.matcher(email).matches()) {
                errores.put("email", "Introduce un email válido");
            }

            if (password.isBlank() || password.length() < 6) {
                errores.put("password", "La contraseña debe tener al menos 6 caracteres");
            }

            if (!telefono.isBlank() && telefono.length() > 30) {
                errores.put("telefono", "El teléfono es demasiado largo");
            }

            if (direccion.length() > 255) {
                errores.put("direccion", "La dirección no puede superar 255 caracteres");
            }

            if (!errores.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Revisa los datos del formulario",
                        "errores", errores
                ));
            }

            Integer id = usuarioService.registrarCliente(
                    nombre,
                    email,
                    password,
                    telefono.isBlank() ? null : telefono,
                    direccion.isBlank() ? null : direccion
            );

            if (id == null || id <= 0) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El email ya está registrado"
                ));
            }

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Cuenta creada correctamente",
                    "idUsuario", id
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo crear la cuenta"
            ));
        }
    }

    private String texto(Object valor) {
        if (valor == null) {
            return "";
        }

        return valor.toString().trim();
    }
}
