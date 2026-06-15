package com.daw.adoptauncompanero.controladores.rest;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.entities.ProductoEntity;
import com.daw.adoptauncompanero.servicio.interfaces.ProductoService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
@CrossOrigin("*")
public class ProductosRestController {

    private final ProductoService productoService;

    @GetMapping
    public List<ProductoEntity> listar() {
        return productoService.listar();
    }

    @GetMapping("/admin")
    public List<ProductoEntity> listarAdmin() {
        return productoService.listar();
    }

    @GetMapping("/{id}")
    public ProductoEntity obtener(@PathVariable Long id) {
        return productoService.obtener(id);
    }

    @PostMapping
    public ProductoEntity crear(@RequestBody ProductoEntity producto) {
        return productoService.guardar(producto);
    }

    @PutMapping("/{id}")
    public ProductoEntity actualizar(
            @PathVariable Long id,
            @RequestBody ProductoEntity producto
    ) {
        return productoService.actualizar(id, producto);
    }

    // ==========================
    // NUEVO ENDPOINT
    // ==========================
    @PutMapping("/{id}/visibilidad")
    public ProductoEntity cambiarVisibilidad(
            @PathVariable Long id
    ) {
        return productoService.cambiarVisibilidad(id);
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
    }
}