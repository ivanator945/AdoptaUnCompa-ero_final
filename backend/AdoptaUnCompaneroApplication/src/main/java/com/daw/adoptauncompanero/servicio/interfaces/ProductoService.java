package com.daw.adoptauncompanero.servicio.interfaces;

import com.daw.adoptauncompanero.entities.ProductoEntity;
import com.daw.adoptauncompanero.repositorios.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;

    public List<ProductoEntity> listar() {
        return productoRepository.findAll();
    }

    public ProductoEntity obtener(Long id) {
        return productoRepository.findById(id).orElse(null);
    }

    public ProductoEntity guardar(ProductoEntity producto) {

        if (producto.getActivo() == null) {
            producto.setActivo(true);
        }

        return productoRepository.save(producto);
    }

    public ProductoEntity actualizar(Long id, ProductoEntity producto) {

        ProductoEntity existente = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        existente.setNombre(producto.getNombre());
        existente.setDescripcion(producto.getDescripcion());
        existente.setPrecio(producto.getPrecio());
        existente.setStock(producto.getStock());
        existente.setImagen(producto.getImagen());
        existente.setImagenes(producto.getImagenes());
        existente.setEspecificaciones(producto.getEspecificaciones());
        existente.setActivo(producto.getActivo());

        return productoRepository.save(existente);
    }

    // ==========================
    // NUEVO MÉTODO
    // ==========================
    public ProductoEntity cambiarVisibilidad(Long id) {

        ProductoEntity producto = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        producto.setActivo(!Boolean.TRUE.equals(producto.getActivo()));

        return productoRepository.save(producto);
    }

    public void eliminar(Long id) {
        productoRepository.deleteById(id);
    }
}