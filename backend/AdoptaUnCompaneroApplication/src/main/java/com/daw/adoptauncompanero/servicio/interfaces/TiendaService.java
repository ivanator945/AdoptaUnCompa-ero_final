package com.daw.adoptauncompanero.servicio.interfaces;

import com.daw.adoptauncompanero.entities.PedidoEntity;
import com.daw.adoptauncompanero.entities.ProductoEntity;

import java.util.List;

public interface TiendaService {
    List<ProductoEntity> listarProductos();
    ProductoEntity guardarProducto(ProductoEntity producto);
    void eliminarProducto(Long id);
    PedidoEntity realizarCompra(Long usuarioId, Long productoId, Integer cantidad);
	PedidoEntity comprar(Long usuarioId, Long productoId, Integer cantidad);
}