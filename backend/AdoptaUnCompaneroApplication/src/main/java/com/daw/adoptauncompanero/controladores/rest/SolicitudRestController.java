package com.daw.adoptauncompanero.controladores.rest;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.daw.adoptauncompanero.dtos.HistorialEstadoDTO;
import com.daw.adoptauncompanero.dtos.SolicitudDTO;
import com.daw.adoptauncompanero.entities.SolicitudAdopcionEntity;
import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.repositorios.SolicitudAdopcionRepository;
import com.daw.adoptauncompanero.repositorios.UsuarioRepository;
import com.daw.adoptauncompanero.servicio.interfaces.EmailService;
import com.daw.adoptauncompanero.servicio.interfaces.PdfService;
import com.daw.adoptauncompanero.servicio.interfaces.SolicitudService;

@RestController
@RequestMapping("/api/solicitudes")
@CrossOrigin(origins = "http://localhost:5173")
public class SolicitudRestController {

    private static final Logger log = LoggerFactory.getLogger(SolicitudRestController.class);

    private final SolicitudService solicitudService;
    private final UsuarioRepository usuarioRepository;
    private final SolicitudAdopcionRepository solicitudRepository;
    private final PdfService pdfService;
    private final EmailService emailService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public SolicitudRestController(
            SolicitudService solicitudService,
            UsuarioRepository usuarioRepository,
            SolicitudAdopcionRepository solicitudRepository,
            PdfService pdfService,
            EmailService emailService
    ) {
        this.solicitudService = solicitudService;
        this.usuarioRepository = usuarioRepository;
        this.solicitudRepository = solicitudRepository;
        this.pdfService = pdfService;
        this.emailService = emailService;
    }

    @GetMapping
    public ResponseEntity<List<SolicitudDTO>> listarSolicitudesAdmin() {
        return ResponseEntity.ok(
                solicitudService.buscarSolicitudes(null, null, null, null)
        );
    }

    @GetMapping("/mias")
    public ResponseEntity<List<SolicitudDTO>> listarMisSolicitudes(
            Principal principal
    ) {
        UsuarioEntity usuario = obtenerUsuario(principal);

        return ResponseEntity.ok(
                solicitudService.listarSolicitudesPorUsuario(usuario.getIdUsuario())
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crearSolicitud(
            @RequestBody Map<String, Object> datos,
            Principal principal
    ) {
        UsuarioEntity usuario = obtenerUsuario(principal);

        Object idAnimalRaw = datos.get("idAnimal");

        if (idAnimalRaw == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "El idAnimal es obligatorio"
            ));
        }

        Integer idAnimal = Integer.valueOf(idAnimalRaw.toString());

        String comentarios = datos.get("comentarios") == null
                ? ""
                : datos.get("comentarios").toString().trim();

        Integer resultado = solicitudService.iniciarSolicitud(
                usuario.getIdUsuario(),
                idAnimal,
                comentarios
        );

        if (resultado == 0) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Usuario o animal no encontrado"
            ));
        }

        if (resultado == -1) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "El animal ya está adoptado"
            ));
        }

        if (resultado == -2) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Ya tuviste una solicitud para este animal. Si fue rechazada o cancelada, debes probar con otro animal para mantener un flujo seguro y compatible."
            ));
        }

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "idSolicitud", resultado,
                "mensaje", "Solicitud creada correctamente"
        ));
    }

    @PutMapping("/{idSolicitud}/estado")
    public ResponseEntity<Map<String, Object>> cambiarEstado(
            @PathVariable Integer idSolicitud,
            @RequestBody Map<String, Object> datos
    ) {
        Object idEstadoRaw = datos.get("idEstadoNuevo");

        if (idEstadoRaw == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "El idEstadoNuevo es obligatorio"
            ));
        }

        Integer idEstadoNuevo = Integer.valueOf(idEstadoRaw.toString());

        String comentarioAdmin = datos.get("comentarioAdmin") == null
                ? ""
                : datos.get("comentarioAdmin").toString().trim();

        Integer resultado = solicitudService.cambiarEstado(
                idSolicitud,
                idEstadoNuevo,
                comentarioAdmin
        );

        if (resultado == 0) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Solicitud o estado no encontrado"
            ));
        }

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "idSolicitud", resultado,
                "mensaje", "Estado actualizado correctamente"
        ));
    }

    @DeleteMapping("/{idSolicitud}")
    public ResponseEntity<Map<String, Object>> cancelar(
            @PathVariable Integer idSolicitud,
            Principal principal
    ) {
        UsuarioEntity usuario = obtenerUsuario(principal);

        Integer resultado = solicitudService.cancelarSolicitud(
                idSolicitud,
                usuario.getIdUsuario()
        );

        if (resultado == 0) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Solicitud no encontrada"
            ));
        }

        if (resultado == -1) {
            return ResponseEntity.status(403).body(Map.of(
                    "ok", false,
                    "mensaje", "No puedes cancelar una solicitud de otro usuario"
            ));
        }

        if (resultado == -2) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Solo se pueden cancelar solicitudes en revisión"
            ));
        }

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "idSolicitud", resultado,
                "mensaje", "Solicitud cancelada correctamente. La verás en historial y se ocultará de la vista principal pasadas 24 horas."
        ));
    }

    @GetMapping("/{idSolicitud}/historial")
    public ResponseEntity<List<HistorialEstadoDTO>> historial(
            @PathVariable Integer idSolicitud
    ) {
        return ResponseEntity.ok(
                solicitudService.obtenerHistorial(idSolicitud)
        );
    }


    @PostMapping("/{idSolicitud}/cuestionario/enviar")
    public ResponseEntity<Map<String, Object>> enviarCuestionario(
            @PathVariable Integer idSolicitud
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

            solicitud.setCuestionarioHabilitado(true);
            solicitud.setCuestionarioCompletado(false);
            solicitud.setFechaEnvioCuestionario(LocalDateTime.now());
            solicitud.setFechaRespuestaCuestionario(null);
            solicitud.setRespuestasCuestionario(null);
            solicitudRepository.save(solicitud);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "idSolicitud", idSolicitud,
                    "mensaje", "Cuestionario habilitado para el cliente",
                    "cuestionarioHabilitado", true,
                    "cuestionarioCompletado", false
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo enviar el cuestionario: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @GetMapping("/{idSolicitud}/cuestionario")
    public ResponseEntity<Map<String, Object>> obtenerCuestionario(
            @PathVariable Integer idSolicitud,
            Principal principal
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

            UsuarioEntity usuario = obtenerUsuario(principal);
            boolean esPropietario = solicitud.getUsuario() != null
                    && solicitud.getUsuario().getIdUsuario().equals(usuario.getIdUsuario());

            if (!esPropietario) {
                return ResponseEntity.status(403).body(Map.of(
                        "ok", false,
                        "mensaje", "No puedes ver el cuestionario de otra solicitud"
                ));
            }

            return ResponseEntity.ok(crearRespuestaCuestionario(solicitud, false));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo cargar el cuestionario: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @GetMapping("/{idSolicitud}/cuestionario/admin")
    public ResponseEntity<Map<String, Object>> obtenerResultadoCuestionarioAdmin(
            @PathVariable Integer idSolicitud
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

            return ResponseEntity.ok(crearRespuestaCuestionario(solicitud, true));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo cargar el resultado: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @PostMapping("/{idSolicitud}/cuestionario/responder")
    public ResponseEntity<Map<String, Object>> responderCuestionario(
            @PathVariable Integer idSolicitud,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

            UsuarioEntity usuario = obtenerUsuario(principal);
            boolean esPropietario = solicitud.getUsuario() != null
                    && solicitud.getUsuario().getIdUsuario().equals(usuario.getIdUsuario());

            if (!esPropietario) {
                return ResponseEntity.status(403).body(Map.of(
                        "ok", false,
                        "mensaje", "No puedes responder el cuestionario de otra solicitud"
                ));
            }

            if (!Boolean.TRUE.equals(solicitud.getCuestionarioHabilitado())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El administrador todavía no ha habilitado el cuestionario"
                ));
            }

            if (Boolean.TRUE.equals(solicitud.getCuestionarioCompletado())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El cuestionario ya fue completado y está bloqueado"
                ));
            }

            Object respuestas = body.get("respuestas");
            if (!(respuestas instanceof Map<?, ?> mapa) || mapa.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Debes responder el cuestionario antes de terminar"
                ));
            }

            for (Object valor : mapa.values()) {
                String texto = valor == null ? "" : valor.toString().trim();
                long palabras = java.util.Arrays.stream(texto.split("\\s+")).filter(p -> !p.isBlank()).count();
                if (palabras < 8) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "ok", false,
                            "mensaje", "Todas las respuestas deben tener mínimo 8 palabras"
                    ));
                }
            }

            solicitud.setRespuestasCuestionario(objectMapper.writeValueAsString(respuestas));
            solicitud.setCuestionarioCompletado(true);
            solicitud.setFechaRespuestaCuestionario(LocalDateTime.now());
            solicitudRepository.save(solicitud);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "idSolicitud", idSolicitud,
                    "mensaje", "Cuestionario enviado correctamente. El administrador revisará tus respuestas.",
                    "cuestionarioCompletado", true
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "No se pudo guardar el cuestionario: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @GetMapping("/{idSolicitud}/pdf")
    public ResponseEntity<?> descargarPdf(
            @PathVariable Integer idSolicitud
    ) {
        try {
            byte[] pdf = pdfService.generarPdfSolicitud(idSolicitud);

            if (pdf == null || pdf.length == 0) {
                return ResponseEntity.internalServerError().body(Map.of(
                        "ok", false,
                        "mensaje", "No se pudo generar el PDF o está vacío"
                ));
            }

            ByteArrayResource resource = new ByteArrayResource(pdf);

            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"solicitud_" + idSolicitud + ".pdf\""
                    )
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(pdf.length)
                    .body(resource);

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.internalServerError().body(Map.of(
                    "ok", false,
                    "mensaje", "Error generando PDF: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @PostMapping("/{idSolicitud}/enviar-pdf")
    public ResponseEntity<?> enviarPdfPorCorreo(
            @PathVariable Integer idSolicitud
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException(
                            "Solicitud no encontrada con ID: " + idSolicitud
                    ));

            if (solicitud.getUsuario() == null) {
                return ResponseEntity.internalServerError().body(Map.of(
                        "ok", false,
                        "mensaje", "La solicitud no tiene usuario asociado"
                ));
            }

            if (solicitud.getAnimal() == null) {
                return ResponseEntity.internalServerError().body(Map.of(
                        "ok", false,
                        "mensaje", "La solicitud no tiene animal asociado"
                ));
            }

            if (!Boolean.TRUE.equals(solicitud.getCuestionarioCompletado())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Primero el cliente debe completar el cuestionario de adopción"
                ));
            }

            String estadoSolicitud = solicitud.getEstado() == null ? "" : solicitud.getEstado().getNombre();
            if (!"APROBADA".equalsIgnoreCase(estadoSolicitud) && !"ACEPTADA".equalsIgnoreCase(estadoSolicitud)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El administrador debe aprobar manualmente la solicitud antes de enviar el PDF para firma"
                ));
            }

            String destino = solicitud.getUsuario().getEmail();
            String nombreUsuario = solicitud.getUsuario().getNombre();
            String nombreAnimal = solicitud.getAnimal().getNombre();

            if (destino == null || destino.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El usuario no tiene email registrado"
                ));
            }

            byte[] pdf = pdfService.generarPdfSolicitud(idSolicitud);

            if (pdf == null || pdf.length == 0) {
                return ResponseEntity.internalServerError().body(Map.of(
                        "ok", false,
                        "mensaje", "No se pudo generar el PDF"
                ));
            }

            log.debug("Preparando envío de PDF de solicitud id={} destino={} animal={} bytes={}", idSolicitud, destino, nombreAnimal, pdf.length);

            emailService.enviarPdfSolicitudParaFirma(
                    destino,
                    nombreUsuario,
                    nombreAnimal,
                    pdf
            );

            solicitud.setPdfEnviado(true);
            solicitud.setFechaEnvioPdf(LocalDateTime.now());

            solicitudRepository.save(solicitud);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "PDF enviado correctamente por Gmail a " + destino,
                    "idSolicitud", idSolicitud,
                    "pdfEnviado", true,
                    "emailEnviado", true
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.internalServerError().body(Map.of(
                    "ok", false,
                    "mensaje", "Gmail no pudo enviar el PDF: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @PostMapping(
            value = "/{idSolicitud}/pdf-firmado",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> subirPdfFirmado(
            @PathVariable Integer idSolicitud,
            @RequestParam("archivo") MultipartFile archivo,
            Authentication authentication
    ) {
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(401).body(Map.of(
                        "ok", false,
                        "mensaje", "Usuario no autenticado"
                ));
            }

            UsuarioEntity usuario = usuarioRepository.findByEmail(authentication.getName());

            if (usuario == null) {
                return ResponseEntity.status(401).body(Map.of(
                        "ok", false,
                        "mensaje", "Usuario no encontrado"
                ));
            }

            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException(
                            "Solicitud no encontrada con ID: " + idSolicitud
                    ));

            if (solicitud.getUsuario() == null) {
                return ResponseEntity.internalServerError().body(Map.of(
                        "ok", false,
                        "mensaje", "La solicitud no tiene usuario asociado"
                ));
            }

            boolean esPropietario = solicitud.getUsuario()
                    .getIdUsuario()
                    .equals(usuario.getIdUsuario());

            if (!esPropietario) {
                return ResponseEntity.status(403).body(Map.of(
                        "ok", false,
                        "mensaje", "No puedes subir documentos para una solicitud de otro usuario"
                ));
            }

            String estadoSolicitud = solicitud.getEstado() == null ? "" : solicitud.getEstado().getNombre();
            if (!"APROBADA".equalsIgnoreCase(estadoSolicitud)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El PDF firmado solo se puede subir cuando la solicitud esté aceptada/aprobada"
                ));
            }

            if (Boolean.TRUE.equals(solicitud.getCuestionarioHabilitado())
                    && !Boolean.TRUE.equals(solicitud.getCuestionarioCompletado())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Completa primero el cuestionario de adopción"
                ));
            }

            if (archivo == null || archivo.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El archivo PDF es obligatorio"
                ));
            }

            String nombreOriginal = archivo.getOriginalFilename() == null
                    ? "documento.pdf"
                    : archivo.getOriginalFilename();

            String nombreLower = nombreOriginal.toLowerCase();

            if (!nombreLower.endsWith(".pdf")) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Solo se permiten archivos PDF"
                ));
            }

            if (archivo.getSize() > 10 * 1024 * 1024) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El PDF no puede superar los 10MB"
                ));
            }

            Path carpeta = Paths.get(uploadDir, "pdf-firmados")
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(carpeta);

            String nombreSeguro =
                    "solicitud_" +
                    idSolicitud +
                    "_usuario_" +
                    usuario.getIdUsuario() +
                    "_firmada_" +
                    System.currentTimeMillis() +
                    ".pdf";

            Path destino = carpeta.resolve(nombreSeguro)
                    .toAbsolutePath()
                    .normalize();

            if (!destino.startsWith(carpeta)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Nombre de archivo no válido"
                ));
            }

            Files.copy(
                    archivo.getInputStream(),
                    destino,
                    StandardCopyOption.REPLACE_EXISTING
            );

            solicitud.setRutaPdfFirmado(destino.toString());
            solicitud.setFechaSubidaPdfFirmado(LocalDateTime.now());

            solicitudRepository.save(solicitud);

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "PDF firmado subido correctamente",
                    "idSolicitud", idSolicitud,
                    "archivo", nombreSeguro
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.internalServerError().body(Map.of(
                    "ok", false,
                    "mensaje", "Error al subir PDF firmado: " + obtenerMensajeCompleto(e)
            ));
        }
    }

    @GetMapping("/documentos/enviados")
    public ResponseEntity<?> documentosEnviados() {
        List<Map<String, Object>> lista = solicitudRepository
                .listarPdfEnviados()
                .stream()
                .map(this::mapDocumento)
                .toList();

        return ResponseEntity.ok(lista);
    }

    @GetMapping("/documentos/recibidos")
    public ResponseEntity<?> documentosRecibidos() {
        List<Map<String, Object>> lista = solicitudRepository
                .listarPdfRecibidosFirmados()
                .stream()
                .map(this::mapDocumento)
                .toList();

        return ResponseEntity.ok(lista);
    }

    @GetMapping("/{idSolicitud}/pdf-firmado")
    public ResponseEntity<?> descargarPdfFirmado(
            @PathVariable Integer idSolicitud
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException(
                            "Solicitud no encontrada con ID: " + idSolicitud
                    ));

            String ruta = solicitud.getRutaPdfFirmado();

            if (ruta == null || ruta.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Esta solicitud no tiene PDF firmado"
                ));
            }

            File file = new File(ruta);

            if (!file.exists()) {
                return ResponseEntity.notFound().build();
            }

            FileSystemResource resource = new FileSystemResource(file);

            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"solicitud_" + idSolicitud + "_firmada.pdf\""
                    )
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(file.length())
                    .body(resource);

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.internalServerError().body(Map.of(
                    "ok", false,
                    "mensaje", "Error descargando PDF firmado: " + obtenerMensajeCompleto(e)
            ));
        }
    }


    private Map<String, Object> crearRespuestaCuestionario(SolicitudAdopcionEntity solicitud, boolean incluirRespuestas) throws Exception {
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("ok", true);
        respuesta.put("idSolicitud", solicitud.getIdSolicitud());
        respuesta.put("cuestionarioHabilitado", Boolean.TRUE.equals(solicitud.getCuestionarioHabilitado()));
        respuesta.put("cuestionarioCompletado", Boolean.TRUE.equals(solicitud.getCuestionarioCompletado()));
        respuesta.put("fechaEnvioCuestionario", solicitud.getFechaEnvioCuestionario());
        respuesta.put("fechaRespuestaCuestionario", solicitud.getFechaRespuestaCuestionario());
        respuesta.put("cliente", solicitud.getUsuario() == null ? "Cliente" : solicitud.getUsuario().getNombre());
        respuesta.put("email", solicitud.getUsuario() == null ? "" : solicitud.getUsuario().getEmail());
        respuesta.put("animal", solicitud.getAnimal() == null ? "Animal" : solicitud.getAnimal().getNombre());
        respuesta.put("preguntas", generarPreguntasCuestionario(solicitud));

        if (incluirRespuestas && solicitud.getRespuestasCuestionario() != null && !solicitud.getRespuestasCuestionario().isBlank()) {
            respuesta.put("respuestas", objectMapper.readValue(solicitud.getRespuestasCuestionario(), Map.class));
        } else {
            respuesta.put("respuestas", new LinkedHashMap<>());
        }

        return respuesta;
    }

    private List<Map<String, Object>> generarPreguntasCuestionario(SolicitudAdopcionEntity solicitud) {
        String animal = solicitud.getAnimal() == null ? "este animal" : solicitud.getAnimal().getNombre();
        String cliente = solicitud.getUsuario() == null ? "cliente" : solicitud.getUsuario().getNombre();
        List<Map<String, Object>> preguntas = new ArrayList<>();
        preguntas.add(Map.of("id", "motivacion", "texto", "Hola " + cliente + ", ¿por qué te gustaría adoptar a " + animal + "?"));
        preguntas.add(Map.of("id", "hogar", "texto", "¿Cómo es el hogar donde viviría " + animal + " y con quién conviviría?"));
        preguntas.add(Map.of("id", "tiempo", "texto", "¿Cuánto tiempo diario podrías dedicarle y cómo organizarías sus rutinas?"));
        preguntas.add(Map.of("id", "experiencia", "texto", "¿Has convivido antes con animales? Cuéntanos tu experiencia."));
        preguntas.add(Map.of("id", "compromiso", "texto", "¿Qué harías si surgieran gastos veterinarios, adaptación difícil o cambios en tu vida?"));
        return preguntas;
    }

    private Map<String, Object> mapDocumento(
            SolicitudAdopcionEntity s
    ) {
        Map<String, Object> map = new LinkedHashMap<>();

        map.put("idSolicitud", s.getIdSolicitud());
        map.put("nombreUsuario", s.getUsuario() != null ? s.getUsuario().getNombre() : "");
        map.put("emailUsuario", s.getUsuario() != null ? s.getUsuario().getEmail() : "");
        map.put("nombreAnimal", s.getAnimal() != null ? s.getAnimal().getNombre() : "");
        map.put("estado", s.getEstado() != null ? s.getEstado().getNombre() : "");
        map.put("pdfEnviado", Boolean.TRUE.equals(s.getPdfEnviado()));
        map.put("fechaEnvioPdf", s.getFechaEnvioPdf());
        map.put("rutaPdfFirmado", s.getRutaPdfFirmado() == null ? "" : s.getRutaPdfFirmado());
        map.put("fechaSubidaPdfFirmado", s.getFechaSubidaPdfFirmado());
        map.put("cuestionarioHabilitado", Boolean.TRUE.equals(s.getCuestionarioHabilitado()));
        map.put("cuestionarioCompletado", Boolean.TRUE.equals(s.getCuestionarioCompletado()));
        map.put("fechaEnvioCuestionario", s.getFechaEnvioCuestionario());
        map.put("fechaRespuestaCuestionario", s.getFechaRespuestaCuestionario());
        try { map.put("fechaUltimoCambio", s.getClass().getMethod("getFechaUltimoCambio").invoke(s)); } catch (Exception ignored) {}

        return map;
    }

    private UsuarioEntity obtenerUsuario(
            Principal principal
    ) {
        if (principal == null) {
            throw new IllegalStateException("Usuario no autenticado");
        }

        UsuarioEntity usuario = usuarioRepository.findByEmail(principal.getName());

        if (usuario == null) {
            throw new IllegalStateException("Usuario no encontrado");
        }

        return usuario;
    }

    private String obtenerMensajeCompleto(Exception e) {
        StringBuilder sb = new StringBuilder();

        Throwable actual = e;

        while (actual != null) {
            if (actual.getMessage() != null && !actual.getMessage().isBlank()) {
                if (sb.length() > 0) {
                    sb.append(" | Causa: ");
                }

                sb.append(actual.getMessage());
            }

            actual = actual.getCause();
        }

        return sb.length() == 0
                ? e.getClass().getSimpleName()
                : sb.toString();
    }
}