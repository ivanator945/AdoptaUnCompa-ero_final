package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.NoticiaDTO;
import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.entities.NoticiaEntity;
import com.daw.adoptauncompanero.servicio.interfaces.NoticiaService;
import com.daw.adoptauncompanero.servicio.interfaces.UsuarioService;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class ApiRestController {

    private final UsuarioService usuarioService;
    private final NoticiaService noticiaService;

    public ApiRestController(
            UsuarioService usuarioService,
            NoticiaService noticiaService
    ) {
        this.usuarioService = usuarioService;
        this.noticiaService = noticiaService;
    }

    // =============================================================
    // USUARIO ACTUAL
    // GET /api/me
    // =============================================================

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> miSesion(
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.ok(
                    Map.of("autenticado", false)
            );
        }

        UsuarioEntity u = usuarioService.obtenerPorEmail(
                principal.getName()
        );

        if (u == null) {
            return ResponseEntity.ok(
                    Map.of("autenticado", false)
            );
        }

        Map<String, Object> resp = new HashMap<>();

        resp.put("autenticado", true);
        resp.put("idUsuario", u.getIdUsuario());
        resp.put("nombre", u.getNombre());
        resp.put("email", u.getEmail());
        resp.put("telefono", u.getTelefono());
        resp.put("direccion", u.getDireccion());

        return ResponseEntity.ok(resp);
    }

    @PutMapping("/me")
    public ResponseEntity<Map<String, Object>> actualizarMiSesion(
            Principal principal,
            @RequestBody Map<String, Object> body
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "mensaje", "No autorizado"
            ));
        }

        UsuarioEntity u = usuarioService.obtenerPorEmail(principal.getName());

        if (u == null) {
            return ResponseEntity.status(404).body(Map.of(
                    "ok", false,
                    "mensaje", "Usuario no encontrado"
            ));
        }

        String nombre = texto(body.get("nombre"));
        String telefono = texto(body.get("telefono"));
        String direccion = texto(body.get("direccion"));

        if (nombre.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "El nombre es obligatorio"
            ));
        }

        usuarioService.actualizarDatosPersonales(
                u.getIdUsuario(),
                nombre,
                telefono.isBlank() ? null : telefono,
                direccion.isBlank() ? null : direccion
        );

        UsuarioEntity actualizado = usuarioService.obtenerPorId(u.getIdUsuario());

        Map<String, Object> resp = new HashMap<>();
        resp.put("ok", true);
        resp.put("mensaje", "Datos actualizados correctamente");
        resp.put("idUsuario", actualizado.getIdUsuario());
        resp.put("nombre", actualizado.getNombre());
        resp.put("email", actualizado.getEmail());
        resp.put("telefono", actualizado.getTelefono());
        resp.put("direccion", actualizado.getDireccion());

        return ResponseEntity.ok(resp);
    }

    private String texto(Object valor) {
        if (valor == null) {
            return "";
        }

        return valor.toString().trim();
    }

    // =============================================================
    // NOTICIAS PUBLICAS
    // GET /api/noticias
    // GET /api/noticias/destacadas?cantidad=5
    // =============================================================

    @GetMapping("/noticias")
    public ResponseEntity<List<NoticiaDTO>> listarNoticias() {
        return ResponseEntity.ok(
                noticiaService.listarPublicadas()
        );
    }

    @GetMapping("/noticias/destacadas")
    public ResponseEntity<List<NoticiaDTO>> noticiasDestacadas(
            @RequestParam(defaultValue = "5") int cantidad
    ) {
        return ResponseEntity.ok(
                noticiaService.listarDestacadas(cantidad)
        );
    }

    @GetMapping("/noticias/{id}")
    public ResponseEntity<?> obtenerNoticiaPublica(
            @PathVariable Integer id
    ) {
        NoticiaEntity n = noticiaService.obtenerPorId(id);

        if (n == null) {
            return ResponseEntity.status(404).body(Map.of(
                    "ok", false,
                    "mensaje", "Noticia no encontrada"
            ));
        }

        if (Boolean.FALSE.equals(n.getPublicada())) {
            return ResponseEntity.status(404).body(Map.of(
                    "ok", false,
                    "mensaje", "Noticia no disponible"
            ));
        }

        Map<String, Object> resp = new HashMap<>();

        resp.put("idNoticia", n.getIdNoticia());
        resp.put("id", n.getIdNoticia());
        resp.put("titulo", n.getTitulo());
        resp.put("subtitulo", n.getSubtitulo());
        resp.put("resumen", n.getSubtitulo());
        resp.put("contenido", n.getContenido());
        resp.put("imagen", n.getImagen());
        resp.put("imagenesCuerpo", n.getImagenesCuerpo());
        resp.put("imagenesContenido", n.getImagenesCuerpo());
        resp.put("autor", n.getAutor());
        resp.put("fechaPublicacion", n.getFechaPublicacion());
        resp.put("fecha", n.getFechaPublicacion());
        resp.put("publicada", n.getPublicada());
        resp.put("categoria", n.getCategoria() == null || n.getCategoria().isBlank() ? "Actualidad" : n.getCategoria());
        resp.put("destacada", Boolean.TRUE.equals(n.getDestacada()));

        return ResponseEntity.ok(resp);
    }

}