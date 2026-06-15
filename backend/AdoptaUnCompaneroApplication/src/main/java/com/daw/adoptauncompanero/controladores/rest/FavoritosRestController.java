package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.FavoritoDTO;
import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.servicio.interfaces.FavoritoService;
import com.daw.adoptauncompanero.servicio.interfaces.UsuarioService;

@RestController
@RequestMapping("/api/favoritos")
public class FavoritosRestController {

    private final FavoritoService favoritoService;
    private final UsuarioService usuarioService;

    public FavoritosRestController(
            FavoritoService favoritoService,
            UsuarioService usuarioService
    ) {
        this.favoritoService = favoritoService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public ResponseEntity<List<FavoritoDTO>> listar(Principal principal) {
        UsuarioEntity usuario = obtenerUsuario(principal);
        return ResponseEntity.ok(
                favoritoService.listarFavoritosPorUsuario(usuario.getIdUsuario())
        );
    }

    @PostMapping("/{idAnimal}")
    public ResponseEntity<Map<String, Object>> agregar(
            @PathVariable Integer idAnimal,
            Principal principal
    ) {
        UsuarioEntity usuario = obtenerUsuario(principal);

        Integer resultado = favoritoService.agregarFavorito(
                usuario.getIdUsuario(),
                idAnimal
        );

        return ResponseEntity.ok(Map.of(
                "ok", resultado == 1,
                "resultado", resultado
        ));
    }

    @DeleteMapping("/{idAnimal}")
    public ResponseEntity<Map<String, Object>> quitar(
            @PathVariable Integer idAnimal,
            Principal principal
    ) {
        UsuarioEntity usuario = obtenerUsuario(principal);

        Integer resultado = favoritoService.quitarFavorito(
                usuario.getIdUsuario(),
                idAnimal
        );

        return ResponseEntity.ok(Map.of(
                "ok", resultado == 1,
                "resultado", resultado
        ));
    }

    private UsuarioEntity obtenerUsuario(Principal principal) {
        if (principal == null) {
            throw new IllegalStateException("Usuario no autenticado");
        }

        UsuarioEntity usuario = usuarioService.obtenerPorEmail(principal.getName());

        if (usuario == null) {
            throw new IllegalStateException("Usuario no encontrado");
        }

        return usuario;
    }
}