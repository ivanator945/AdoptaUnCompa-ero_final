package com.daw.adoptauncompanero.controladores.rest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.entities.NoticiaEntity;
import com.daw.adoptauncompanero.repositorios.NoticiaRepository;

@RestController
@RequestMapping("/api/noticias")
@CrossOrigin(origins = "http://localhost:5173")
public class NoticiasAdminRestController {

    private final NoticiaRepository noticiaRepository;

    public NoticiasAdminRestController(
            NoticiaRepository noticiaRepository
    ) {
        this.noticiaRepository = noticiaRepository;
    }

    @GetMapping("/admin")
    public ResponseEntity<?> listarAdmin() {
        List<Map<String, Object>> noticias = noticiaRepository.findAll()
                .stream()
                .sorted((a, b) -> {
                    LocalDateTime fa = a.getFechaPublicacion();
                    LocalDateTime fb = b.getFechaPublicacion();

                    if (fa == null && fb == null) return 0;
                    if (fa == null) return 1;
                    if (fb == null) return -1;

                    return fb.compareTo(fa);
                })
                .map(this::toMap)
                .toList();

        return ResponseEntity.ok(noticias);
    }

    @PostMapping
    public ResponseEntity<?> crear(
            @RequestBody Map<String, Object> body
    ) {
        try {
            String titulo = texto(body.get("titulo"));
            String resumen = primerTexto(body.get("resumen"), body.get("subtitulo"), body.get("descripcion"));
            String contenido = texto(body.get("contenido"));
            String imagen = primerTexto(body.get("imagen"), body.get("imagenUrl"), body.get("urlImagen"));
            String imagenesCuerpo = primerTexto(body.get("imagenesCuerpo"), body.get("imagenesContenido"), body.get("imagenes_body"));
            String autor = texto(body.get("autor"));
            String categoria = normalizarCategoria(body.get("categoria"));
            Boolean publicada = booleano(body.get("publicada"), true);
            Boolean destacada = booleano(body.get("destacada"), false);

            String error = validar(titulo, resumen, contenido);

            if (error != null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", error
                ));
            }

            NoticiaEntity noticia = new NoticiaEntity();
            noticia.setTitulo(titulo);
            noticia.setSubtitulo(resumen);
            noticia.setContenido(contenido);
            noticia.setImagen(imagen);
            noticia.setImagenesCuerpo(imagenesCuerpo);
            noticia.setAutor(autor.isBlank() ? "AdoptaUnCompañero" : autor);
            noticia.setCategoria(categoria);
            noticia.setPublicada(publicada);
            noticia.setDestacada(destacada);
            noticia.setFechaPublicacion(LocalDateTime.now());
            noticia.setFechaModificacion(LocalDateTime.now());

            NoticiaEntity guardada = noticiaRepository.save(noticia);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Noticia creada correctamente",
                    "noticia", toMap(guardada)
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error creando noticia: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> body
    ) {
        try {
            NoticiaEntity noticia = noticiaRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Noticia no encontrada"));

            String titulo = texto(body.get("titulo"));
            String resumen = primerTexto(body.get("resumen"), body.get("subtitulo"), body.get("descripcion"));
            String contenido = texto(body.get("contenido"));
            String imagen = primerTexto(body.get("imagen"), body.get("imagenUrl"), body.get("urlImagen"));
            String imagenesCuerpo = primerTexto(body.get("imagenesCuerpo"), body.get("imagenesContenido"), body.get("imagenes_body"));
            String autor = texto(body.get("autor"));
            String categoria = normalizarCategoria(body.get("categoria"));
            Boolean publicada = booleano(body.get("publicada"), noticia.getPublicada());
            Boolean destacada = booleano(body.get("destacada"), noticia.getDestacada());

            String error = validar(titulo, resumen, contenido);

            if (error != null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", error
                ));
            }

            noticia.setTitulo(titulo);
            noticia.setSubtitulo(resumen);
            noticia.setContenido(contenido);
            noticia.setImagen(imagen);
            noticia.setImagenesCuerpo(imagenesCuerpo);
            noticia.setAutor(autor.isBlank() ? "AdoptaUnCompañero" : autor);
            noticia.setCategoria(categoria);
            noticia.setPublicada(publicada);
            noticia.setDestacada(destacada);
            noticia.setFechaModificacion(LocalDateTime.now());

            NoticiaEntity actualizada = noticiaRepository.save(noticia);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Noticia actualizada correctamente",
                    "noticia", toMap(actualizada)
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error actualizando noticia: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}/publicar")
    public ResponseEntity<?> cambiarPublicacion(
            @PathVariable Integer id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        try {
            NoticiaEntity noticia = noticiaRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Noticia no encontrada"));

            Boolean publicada = body == null
                    ? !Boolean.TRUE.equals(noticia.getPublicada())
                    : booleano(body.get("publicada"), !Boolean.TRUE.equals(noticia.getPublicada()));

            noticia.setPublicada(publicada);
            noticia.setFechaModificacion(LocalDateTime.now());

            NoticiaEntity actualizada = noticiaRepository.save(noticia);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", publicada ? "Noticia publicada correctamente" : "Noticia ocultada correctamente",
                    "noticia", toMap(actualizada)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cambiando publicación: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}/destacar")
    public ResponseEntity<?> cambiarDestacada(
            @PathVariable Integer id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        try {
            NoticiaEntity noticia = noticiaRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Noticia no encontrada"));

            Boolean destacada = body == null
                    ? !Boolean.TRUE.equals(noticia.getDestacada())
                    : booleano(body.get("destacada"), !Boolean.TRUE.equals(noticia.getDestacada()));

            noticia.setDestacada(destacada);
            noticia.setFechaModificacion(LocalDateTime.now());

            NoticiaEntity actualizada = noticiaRepository.save(noticia);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", destacada ? "Noticia marcada como destacada" : "Noticia quitada de destacadas",
                    "noticia", toMap(actualizada)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cambiando destacada: " + e.getMessage()
            ));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> borrar(
            @PathVariable Integer id
    ) {
        try {
            if (!noticiaRepository.existsById(id)) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Noticia no encontrada"
                ));
            }

            noticiaRepository.deleteById(id);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Noticia eliminada correctamente",
                    "idNoticia", id
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error eliminando noticia: " + e.getMessage()
            ));
        }
    }

    private String validar(
            String titulo,
            String resumen,
            String contenido
    ) {
        if (titulo == null || titulo.isBlank()) {
            return "El título es obligatorio.";
        }

        if (titulo.trim().length() < 5) {
            return "El título debe tener al menos 5 caracteres.";
        }

        if (resumen == null || resumen.isBlank()) {
            return "El resumen es obligatorio.";
        }

        if (resumen.trim().length() < 10) {
            return "El resumen debe tener al menos 10 caracteres.";
        }

        if (contenido == null || contenido.isBlank()) {
            return "El contenido es obligatorio.";
        }

        if (contenido.trim().length() < 20) {
            return "El contenido debe tener al menos 20 caracteres.";
        }

        return null;
    }

    private Map<String, Object> toMap(
            NoticiaEntity n
    ) {
        Map<String, Object> resp = new HashMap<>();

        resp.put("idNoticia", n.getIdNoticia());
        resp.put("id", n.getIdNoticia());
        resp.put("titulo", valor(n.getTitulo()));
        resp.put("subtitulo", valor(n.getSubtitulo()));
        resp.put("resumen", valor(n.getSubtitulo()));
        resp.put("contenido", valor(n.getContenido()));
        resp.put("imagen", valor(n.getImagen()));
        resp.put("imagenesCuerpo", valor(n.getImagenesCuerpo()));
        resp.put("imagenesContenido", valor(n.getImagenesCuerpo()));
        resp.put("autor", valor(n.getAutor()).isBlank() ? "AdoptaUnCompañero" : valor(n.getAutor()));
        resp.put("fechaPublicacion", n.getFechaPublicacion());
        resp.put("fecha", n.getFechaPublicacion());
        resp.put("fechaModificacion", n.getFechaModificacion());
        resp.put("publicada", Boolean.TRUE.equals(n.getPublicada()));
        resp.put("destacada", Boolean.TRUE.equals(n.getDestacada()));
        resp.put("categoria", normalizarCategoria(n.getCategoria()));

        return resp;
    }

    private String primerTexto(Object... valores) {
        for (Object valor : valores) {
            String texto = texto(valor);

            if (!texto.isBlank()) {
                return texto;
            }
        }

        return "";
    }

    private String texto(Object valor) {
        if (valor == null) {
            return "";
        }

        return valor.toString().trim();
    }

    private String valor(String texto) {
        if (texto == null) {
            return "";
        }

        return texto.trim();
    }

    private String normalizarCategoria(Object valor) {
        String texto = texto(valor);
        return texto.isBlank() ? "Actualidad" : texto;
    }

    private String normalizarCategoria(String valor) {
        String texto = valor(valor);
        return texto.isBlank() ? "Actualidad" : texto;
    }

    private Boolean booleano(Object valor, Boolean defecto) {
        if (valor == null) {
            return defecto;
        }

        if (valor instanceof Boolean b) {
            return b;
        }

        String texto = valor.toString().trim().toLowerCase();

        if (texto.isBlank()) {
            return defecto;
        }

        return texto.equals("true") || texto.equals("1") || texto.equals("si") || texto.equals("sí");
    }
}
