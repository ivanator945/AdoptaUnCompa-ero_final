package com.daw.adoptauncompanero.servicio.interfaces;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.adoptauncompanero.dtos.LineaPedidoDTO;
import com.daw.adoptauncompanero.dtos.PedidoDTO;
import com.daw.adoptauncompanero.entities.EstadoPedido;
import com.daw.adoptauncompanero.entities.LineaPedidoEntity;
import com.daw.adoptauncompanero.entities.PedidoEntity;
import com.daw.adoptauncompanero.entities.ProductoEntity;
import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.repositorios.LineaPedidoRepository;
import com.daw.adoptauncompanero.repositorios.PedidoRepository;
import com.daw.adoptauncompanero.repositorios.ProductoRepository;
import com.daw.adoptauncompanero.repositorios.UsuarioRepository;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final LineaPedidoRepository lineaRepository;

    public PedidoService(PedidoRepository pedidoRepository, 
                         ProductoRepository productoRepository,
                         UsuarioRepository usuarioRepository, 
                         LineaPedidoRepository lineaRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.lineaRepository = lineaRepository;
    }

    @Transactional
    public PedidoEntity crearPedido(PedidoDTO dto, Authentication auth) {

        // Cambiado para evitar usar .orElseThrow() por si el IDE no detecta el Optional
        UsuarioEntity usuario = usuarioRepository.findByEmail(auth.getName());
        
        if (usuario == null) {
            throw new RuntimeException("Usuario no encontrado");
        }

        PedidoEntity pedido = new PedidoEntity();
        pedido.setUsuario(usuario);
        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.PENDIENTE);
        pedido.setMetodoPago("TARJETA");
        pedido.setTotal(BigDecimal.ZERO);
        pedido.setLineas(new ArrayList<>());

        PedidoEntity guardado = pedidoRepository.save(pedido);
        BigDecimal total = BigDecimal.ZERO;

        for (LineaPedidoDTO l : dto.getProductos()) {

            // Los repositorios de Spring Data traen Optional por defecto con findById,
            // si aquí también te fallara, puedes cambiarlo por .findById(l.getIdProducto()).orElse(null)
            ProductoEntity producto = productoRepository
                    .findById(l.getIdProducto())
                    .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + l.getIdProducto()));

            if (producto.getStock() < l.getCantidad()) {
                throw new RuntimeException("No hay suficiente stock para el producto: " + producto.getNombre());
            }

            BigDecimal subtotal = producto.getPrecio().multiply(BigDecimal.valueOf(l.getCantidad()));

            LineaPedidoEntity linea = new LineaPedidoEntity();
            linea.setPedido(guardado);
            linea.setProducto(producto);
            linea.setCantidad(l.getCantidad());
            linea.setPrecioUnitario(producto.getPrecio());
            linea.setSubtotal(subtotal);

            lineaRepository.save(linea);

            total = total.add(subtotal);

            producto.setStock(producto.getStock() - l.getCantidad());
            productoRepository.save(producto);
        }

        guardado.setTotal(total);
        return pedidoRepository.save(guardado);
    }

    public List<PedidoEntity> misPedidos(Authentication auth) {
        UsuarioEntity usuario = usuarioRepository.findByEmail(auth.getName());
        
        if (usuario == null) {
            throw new RuntimeException("Usuario no encontrado");
        }

        return pedidoRepository.findByUsuarioIdUsuario(usuario.getIdUsuario());
    }

    public List<PedidoEntity> todos() {
        return pedidoRepository.findAll();
    }
}