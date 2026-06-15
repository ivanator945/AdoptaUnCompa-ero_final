package com.daw.adoptauncompanero.controladores.rest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/noticias")
@CrossOrigin(origins = "http://localhost:5173")
public class NoticiasImagenRestController {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostMapping("/upload-imagen")
    public ResponseEntity<?> subirImagenNoticia(
            @RequestParam("archivo") MultipartFile archivo
    ) {
        try {
            if (archivo == null || archivo.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Debes seleccionar una imagen"
                ));
            }

            String contentType = archivo.getContentType();

            if (
                    contentType == null ||
                    !contentType.startsWith("image/")
            ) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "El archivo debe ser una imagen"
                ));
            }

            if (archivo.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "La imagen no puede superar los 5MB"
                ));
            }

            String nombreOriginal = archivo.getOriginalFilename();

            String extension = ".jpg";

            if (nombreOriginal != null && nombreOriginal.contains(".")) {
                extension = nombreOriginal.substring(
                        nombreOriginal.lastIndexOf(".")
                ).toLowerCase();
            }

            if (
                    !extension.equals(".jpg") &&
                    !extension.equals(".jpeg") &&
                    !extension.equals(".png") &&
                    !extension.equals(".webp")
            ) {
                return ResponseEntity.badRequest().body(Map.of(
                        "ok", false,
                        "mensaje", "Formato no permitido. Usa JPG, PNG o WEBP"
                ));
            }

            Path carpetaNoticias = Paths
                    .get(uploadDir, "noticias")
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(carpetaNoticias);

            String nombreArchivo = "noticia-" + UUID.randomUUID() + extension;

            Path destino = carpetaNoticias
                    .resolve(nombreArchivo)
                    .normalize();

            archivo.transferTo(destino.toFile());

            String url = "http://localhost:8080/uploads/noticias/" + nombreArchivo;

            return ResponseEntity.ok(Map.of(
                    "ok", true,
                    "mensaje", "Imagen subida correctamente",
                    "url", url,
                    "nombreArchivo", nombreArchivo
            ));

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.badRequest().body(Map.of(
                    "ok", false,
                    "mensaje", "Error subiendo imagen: " + e.getMessage()
            ));
        }
    }
}