package com.daw.adoptauncompanero.controladores.rest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.daw.adoptauncompanero.dtos.AnimalDTO;
import com.daw.adoptauncompanero.entities.AnimalEntity;
import com.daw.adoptauncompanero.repositorios.AnimalRepository;
import com.daw.adoptauncompanero.servicio.interfaces.AnimalService;

@RestController
@RequestMapping("/api/animales")
@CrossOrigin(origins = "http://localhost:5173")
public class AnimalesRestController {

    private final AnimalService animalService;
    private final AnimalRepository animalRepository;
    private final JdbcTemplate jdbcTemplate;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public AnimalesRestController(
            AnimalService animalService,
            AnimalRepository animalRepository,
            JdbcTemplate jdbcTemplate
    ) {
        this.animalService = animalService;
        this.animalRepository = animalRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    private Map<String, Object> animalResponse(
            AnimalEntity animal
    ) {
        Map<String, Object> resp = new HashMap<>();

        resp.put("idAnimal", animal.getIdAnimal());
        resp.put("nombre", animal.getNombre() == null ? "" : animal.getNombre());
        resp.put("especie", animal.getEspecie() == null ? "" : animal.getEspecie());
        resp.put("edad", animal.getEdad() == null ? "" : animal.getEdad());
        resp.put("tamano", animal.getTamano() == null ? "" : animal.getTamano());
        resp.put("personalidad", animal.getPersonalidad() == null ? "" : animal.getPersonalidad());
        resp.put("necesidadesEspeciales", animal.getNecesidadesEspeciales() == null ? "" : animal.getNecesidadesEspeciales());
        resp.put("estadoSanitario", animal.getEstadoSanitario() == null ? "" : animal.getEstadoSanitario());
        resp.put("estado", animal.getEstado() == null ? "" : animal.getEstado().name());
        resp.put("fechaAlta", animal.getFechaAlta() == null ? "" : animal.getFechaAlta().toString());

        return resp;
    }

    @GetMapping
    public ResponseEntity<Page<AnimalDTO>> listar(
            @PageableDefault(size = 100, sort = "idAnimal") Pageable pageable
    ) {
        return ResponseEntity.ok(
                animalService.listarAnimalesPaginados(pageable)
        );
    }

    @GetMapping("/especies")
    public ResponseEntity<List<String>> listarEspecies() {
        return ResponseEntity.ok(
                animalService.listarEspeciesDistintas()
        );
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<AnimalDTO>> buscarAnimales(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String especie,
            @RequestParam(required = false) Integer edadMin,
            @RequestParam(required = false) Integer edadMax,
            @RequestParam(required = false) String tamano,
            @RequestParam(required = false) String estado
    ) {
        return ResponseEntity.ok(
                animalService.buscarAnimales(
                        null,
                        nombre,
                        especie,
                        edadMin,
                        edadMax,
                        tamano,
                        estado
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(
            @PathVariable Integer id
    ) {
        try {
            AnimalEntity animal = animalRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Animal no encontrado"));

            Map<String, Object> base = animalResponse(animal);

            List<Map<String, Object>> imagenes = cargarImagenesSeguras(id);

            String imagenPrincipal = "";

            if (!imagenes.isEmpty()) {
                Object valor = imagenes.get(0).get("urlCompleta");
                imagenPrincipal = valor == null ? "" : valor.toString();
            }

            Map<String, Object> respuesta = new HashMap<>();

            respuesta.put("idAnimal", base.get("idAnimal"));
            respuesta.put("nombre", base.get("nombre"));
            respuesta.put("especie", base.get("especie"));
            respuesta.put("edad", base.get("edad"));
            respuesta.put("tamano", base.get("tamano"));
            respuesta.put("personalidad", base.get("personalidad"));
            respuesta.put("necesidadesEspeciales", base.get("necesidadesEspeciales"));
            respuesta.put("estadoSanitario", base.get("estadoSanitario"));
            respuesta.put("estado", base.get("estado"));
            respuesta.put("fechaAlta", base.get("fechaAlta"));
            respuesta.put("imagenPrincipal", imagenPrincipal);
            respuesta.put("imagenes", imagenes);

            return ResponseEntity.ok(respuesta);

        } catch (Exception e) {
            return ResponseEntity.status(404).body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo cargar el animal: " + e.getMessage()
            ));
        }
    }

    @PostMapping
    public ResponseEntity<?> crear(
            @RequestBody AnimalEntity datos
    ) {
        try {
            String errorValidacion = validarAnimal(datos, true);

            if (errorValidacion != null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", errorValidacion
                ));
            }

            AnimalEntity animal = new AnimalEntity();

            animal.setNombre(normalizarTexto(datos.getNombre()));
            animal.setEspecie(normalizarTexto(datos.getEspecie()));
            animal.setEdad(datos.getEdad());
            animal.setTamano(normalizarTexto(datos.getTamano()));
            animal.setPersonalidad(normalizarTexto(datos.getPersonalidad()));
            animal.setNecesidadesEspeciales(normalizarTextoOpcional(datos.getNecesidadesEspeciales()));
            animal.setEstadoSanitario(normalizarTexto(datos.getEstadoSanitario()));

            if (datos.getEstado() != null) {
                animal.setEstado(datos.getEstado());
            } else {
                animal.setEstado(AnimalEntity.EstadoAnimal.DISPONIBLE);
            }

            animal.setFechaAlta(LocalDateTime.now());

            AnimalEntity guardado = animalRepository.save(animal);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Animal creado correctamente",
                    "animal", animalResponse(guardado)
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error creando animal: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Integer id,
            @RequestBody AnimalEntity datos
    ) {
        try {
            AnimalEntity animal = animalRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Animal no encontrado"));

            String errorValidacion = validarAnimal(datos, false);

            if (errorValidacion != null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", errorValidacion
                ));
            }

            animal.setNombre(normalizarTexto(datos.getNombre()));
            animal.setEspecie(normalizarTexto(datos.getEspecie()));
            animal.setEdad(datos.getEdad());
            animal.setTamano(normalizarTexto(datos.getTamano()));
            animal.setPersonalidad(normalizarTexto(datos.getPersonalidad()));
            animal.setNecesidadesEspeciales(normalizarTextoOpcional(datos.getNecesidadesEspeciales()));
            animal.setEstadoSanitario(normalizarTexto(datos.getEstadoSanitario()));

            if (datos.getEstado() != null) {
                animal.setEstado(datos.getEstado());
            }

            AnimalEntity actualizado = animalRepository.save(animal);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Animal actualizado correctamente",
                    "animal", animalResponse(actualizado)
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error actualizando animal: " + e.getMessage()
            ));
        }
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> borrar(
            @PathVariable Integer id
    ) {
        try {
            Integer existe = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM animales
                    WHERE id_animal = ?
                    """, Integer.class, id);

            if (existe == null || existe == 0) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Animal no encontrado"
                ));
            }

            List<Integer> solicitudes = jdbcTemplate.queryForList("""
                    SELECT id_solicitud
                    FROM solicitudes_adopcion
                    WHERE id_animal = ?
                    """, Integer.class, id);

            for (Integer idSolicitud : solicitudes) {
                jdbcTemplate.update("""
                        UPDATE notificaciones
                        SET id_solicitud = NULL
                        WHERE id_solicitud = ?
                        """, idSolicitud);

                ejecutarDeleteSeguro("""
                        DELETE FROM documentos_adopcion
                        WHERE id_solicitud = ?
                        """, idSolicitud);

                ejecutarDeleteSeguro("""
                        DELETE FROM citas_adopcion
                        WHERE id_solicitud = ?
                        """, idSolicitud);

                ejecutarDeleteSeguro("""
                        DELETE FROM historial_estados_solicitud
                        WHERE id_solicitud = ?
                        """, idSolicitud);
            }

            jdbcTemplate.update("""
                    DELETE FROM solicitudes_adopcion
                    WHERE id_animal = ?
                    """, id);

            ejecutarDeleteSeguro("""
                    DELETE FROM favoritos
                    WHERE id_animal = ?
                    """, id);

            borrarImagenesFisicasYRegistros(id);

            jdbcTemplate.update("""
                    DELETE FROM animales
                    WHERE id_animal = ?
                    """, id);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Animal eliminado completamente",
                    "idAnimal", id,
                    "solicitudesEliminadas", solicitudes.size()
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error eliminando animal completamente: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/{id}/imagenes")
    public ResponseEntity<?> listarImagenes(
            @PathVariable Integer id
    ) {
        try {
            return ResponseEntity.ok(
                    cargarImagenesSeguras(id)
            );

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error cargando imagenes: " + e.getMessage()
            ));
        }
    }



    @PostMapping(
            value = "/{id}/imagenes",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<?> subirImagenesAnimal(
            @PathVariable Integer id,
            @RequestParam(value = "archivos", required = false) MultipartFile[] archivos,
            @RequestParam(value = "archivo", required = false) MultipartFile archivo
    ) {
        try {
            if (!animalRepository.existsById(id)) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Animal no encontrado"
                ));
            }

            List<MultipartFile> lista = new ArrayList<>();

            if (archivos != null) {
                for (MultipartFile f : archivos) {
                    if (f != null && !f.isEmpty()) {
                        lista.add(f);
                    }
                }
            }

            if (archivo != null && !archivo.isEmpty()) {
                lista.add(archivo);
            }

            if (lista.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Debes seleccionar al menos una imagen"
                ));
            }

            List<Integer> ids = new ArrayList<>();

            for (MultipartFile f : lista) {
                String contentType = f.getContentType();

                if (contentType == null || !contentType.startsWith("image/")) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "ok", false,
                            "mensaje", "Todos los archivos deben ser imágenes"
                    ));
                }

                if (f.getSize() > 5 * 1024 * 1024) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "ok", false,
                            "mensaje", "Cada imagen debe pesar como máximo 5MB"
                    ));
                }

                Integer idImagen = animalService.subirImagen(id, f);

                if (idImagen != null && idImagen > 0) {
                    ids.add(idImagen);
                }
            }

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", ids.size() == 1 ? "Imagen subida correctamente" : "Imágenes subidas correctamente",
                    "ids", ids,
                    "imagenes", cargarImagenesSeguras(id)
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error subiendo imágenes: " + e.getMessage()
            ));
        }
    }

    @DeleteMapping("/imagenes/{idImagen}")
    public ResponseEntity<?> borrarImagenAnimal(
            @PathVariable Integer idImagen
    ) {
        try {
            Integer idAnimal = null;

            try {
                idAnimal = jdbcTemplate.queryForObject("""
                        SELECT id_animal
                        FROM imagenes_animales
                        WHERE id_imagen = ?
                        """, Integer.class, idImagen);
            } catch (Exception ignored) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Imagen no encontrada"
                ));
            }

            Integer res = animalService.borrarImagen(idImagen);

            if (res == null || res <= 0) {
                return ResponseEntity.status(404).body(Map.of(
                        "ok", false,
                        "mensaje", "Imagen no encontrada"
                ));
            }

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Imagen eliminada correctamente",
                    "idImagen", idImagen,
                    "imagenes", idAnimal == null ? List.of() : cargarImagenesSeguras(idAnimal)
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error borrando imagen: " + e.getMessage()
            ));
        }
    }


    private String validarAnimal(
            AnimalEntity datos,
            boolean esCreacion
    ) {
        if (datos == null) {
            return "Los datos del animal son obligatorios.";
        }

        if (esTextoVacio(datos.getNombre())) {
            return "El nombre del animal es obligatorio.";
        }

        if (normalizarTexto(datos.getNombre()).length() < 2) {
            return "El nombre debe tener al menos 2 caracteres.";
        }

        if (normalizarTexto(datos.getNombre()).length() > 100) {
            return "El nombre no puede superar los 100 caracteres.";
        }

        if (esTextoVacio(datos.getEspecie())) {
            return "La especie del animal es obligatoria.";
        }

        if (normalizarTexto(datos.getEspecie()).length() < 3) {
            return "La especie debe tener al menos 3 caracteres.";
        }

        if (normalizarTexto(datos.getEspecie()).length() > 50) {
            return "La especie no puede superar los 50 caracteres.";
        }

        if (datos.getEdad() == null) {
            return "La edad del animal es obligatoria.";
        }

        if (datos.getEdad() < 0) {
            return "La edad no puede ser negativa.";
        }

        Integer edadMaxima = edadMaximaPermitida(datos.getEspecie());

        if (datos.getEdad() > edadMaxima) {
            return "La edad no es realista para la especie indicada. Para "
                    + normalizarTexto(datos.getEspecie())
                    + " la edad máxima permitida es "
                    + edadMaxima
                    + " años.";
        }

        if (esTextoVacio(datos.getTamano())) {
            return "El tamaño del animal es obligatorio.";
        }

        if (normalizarTexto(datos.getTamano()).length() > 50) {
            return "El tamaño no puede superar los 50 caracteres.";
        }

        if (esTextoVacio(datos.getPersonalidad())) {
            return "La personalidad del animal es obligatoria.";
        }

        if (normalizarTexto(datos.getPersonalidad()).length() < 10) {
            return "La personalidad debe tener al menos 10 caracteres para que la ficha sea más completa.";
        }

        if (esTextoVacio(datos.getEstadoSanitario())) {
            return "El estado sanitario del animal es obligatorio.";
        }

        if (normalizarTexto(datos.getEstadoSanitario()).length() < 5) {
            return "El estado sanitario debe tener al menos 5 caracteres.";
        }

        if (
                datos.getNecesidadesEspeciales() != null &&
                datos.getNecesidadesEspeciales().length() > 1000
        ) {
            return "Las necesidades especiales no pueden superar los 1000 caracteres.";
        }

        if (datos.getEstado() == null && !esCreacion) {
            return "El estado del animal es obligatorio.";
        }

        return null;
    }

    private Integer edadMaximaPermitida(
            String especie
    ) {
        String e = normalizarTexto(especie).toLowerCase();

        if (e.contains("perro")) {
            return 30;
        }

        if (e.contains("gato")) {
            return 30;
        }

        if (e.contains("conejo")) {
            return 15;
        }

        if (e.contains("hamster") || e.contains("hámster")) {
            return 4;
        }

        if (e.contains("cobaya") || e.contains("cuyo")) {
            return 8;
        }

        if (e.contains("huron") || e.contains("hurón")) {
            return 12;
        }

        if (
                e.contains("ave") ||
                e.contains("pajaro") ||
                e.contains("pájaro") ||
                e.contains("loro")
        ) {
            return 80;
        }

        if (e.contains("tortuga")) {
            return 120;
        }

        return 40;
    }

    private boolean esTextoVacio(
            String texto
    ) {
        return texto == null || texto.trim().isEmpty();
    }

    private String normalizarTexto(
            String texto
    ) {
        if (texto == null) {
            return "";
        }

        return texto.trim();
    }

    private String normalizarTextoOpcional(
            String texto
    ) {
        if (texto == null || texto.trim().isEmpty()) {
            return "Ninguna";
        }

        return texto.trim();
    }

    private void borrarImagenesFisicasYRegistros(
            Integer idAnimal
    ) {
        try {
            List<String> imagenes = jdbcTemplate.queryForList("""
                    SELECT url_imagen
                    FROM imagenes_animales
                    WHERE id_animal = ?
                    """, String.class, idAnimal);

            for (String img : imagenes) {
                if (img == null || img.isBlank()) {
                    continue;
                }

                try {
                    String nombreArchivo = Paths.get(img).getFileName().toString();
                    Path ruta = Paths.get(uploadDir).resolve(nombreArchivo).normalize();

                    Files.deleteIfExists(ruta);

                } catch (Exception e) {
                    System.out.println("No se pudo borrar imagen fisica: " + e.getMessage());
                }
            }

            jdbcTemplate.update("""
                    DELETE FROM imagenes_animales
                    WHERE id_animal = ?
                    """, idAnimal);

        } catch (Exception e) {
            System.out.println("No se pudieron borrar imagenes: " + e.getMessage());
        }
    }

    private void ejecutarDeleteSeguro(
            String sql,
            Integer id
    ) {
        try {
            jdbcTemplate.update(sql, id);
        } catch (Exception e) {
            System.out.println("Aviso limpieza secundaria: " + e.getMessage());
        }
    }

    private List<Map<String, Object>> cargarImagenesSeguras(
            Integer idAnimal
    ) {
        try {
            List<Map<String, Object>> imagenes = jdbcTemplate.queryForList("""
                    SELECT
                        id_imagen AS idImagen,
                        id_animal AS idAnimal,
                        url_imagen AS urlImagen,
                        url_imagen AS nombreArchivo
                    FROM imagenes_animales
                    WHERE id_animal = ?
                    ORDER BY id_imagen ASC
                    """, idAnimal);

            return imagenes.stream()
                    .map(img -> {
                        String nombreArchivo = String.valueOf(img.get("nombreArchivo"));

                        String urlCompleta;

                        if (
                                nombreArchivo.startsWith("http://") ||
                                nombreArchivo.startsWith("https://")
                        ) {
                            urlCompleta = nombreArchivo;
                        } else {
                            urlCompleta = "http://localhost:8080/uploads/" + nombreArchivo;
                        }

                        return Map.of(
                                "idImagen", img.get("idImagen"),
                                "idAnimal", img.get("idAnimal"),
                                "nombreArchivo", nombreArchivo,
                                "urlImagen", img.get("urlImagen"),
                                "urlCompleta", urlCompleta
                        );
                    })
                    .collect(Collectors.toList());

        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}