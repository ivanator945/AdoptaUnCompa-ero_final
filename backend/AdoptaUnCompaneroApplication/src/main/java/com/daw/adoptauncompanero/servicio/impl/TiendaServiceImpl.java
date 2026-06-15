package com.daw.adoptauncompanero.servicio.impl;

import com.daw.adoptauncompanero.entities.*;
import com.daw.adoptauncompanero.repositorios.*;
import com.daw.adoptauncompanero.servicio.interfaces.TiendaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TiendaServiceImpl implements TiendaService {

    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    public List<ProductoEntity> listarProductos() {
        return productoRepository.findAll();
    }

    @Override
    public ProductoEntity guardarProducto(ProductoEntity producto) {
        return productoRepository.save(producto);
    }

    @Override
    public void eliminarProducto(Long id) {
        productoRepository.deleteById(id);
    }

    @Override
    public PedidoEntity realizarCompra(Long usuarioId, Long productoId, Integer cantidad) {
        return null;
    }

    @Override
    public PedidoEntity comprar(Long usuarioId, Long productoId, Integer cantidad) {
        return null;
    }
}