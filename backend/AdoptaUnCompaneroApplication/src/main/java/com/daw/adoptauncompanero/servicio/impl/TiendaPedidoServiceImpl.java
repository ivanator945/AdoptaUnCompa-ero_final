package com.daw.adoptauncompanero.servicio.impl;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.adoptauncompanero.dtos.CrearPedidoRequest;
import com.daw.adoptauncompanero.dtos.DetallePedidoDTO;
import com.daw.adoptauncompanero.dtos.PedidoDTO;
import com.daw.adoptauncompanero.servicio.interfaces.TiendaPedidoService;

@Service
public class TiendaPedidoServiceImpl implements TiendaPedidoService {

    private final JdbcTemplate jdbcTemplate;

    public TiendaPedidoServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public PedidoDTO crearPedido(
            String emailUsuario,
            CrearPedidoRequest request
    ) {
        Integer idUsuario = obtenerIdUsuario(emailUsuario);

        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("El pedido no tiene productos");
        }

        BigDecimal total = BigDecimal.ZERO;
        List<ItemCalculado> itemsCalculados = new ArrayList<>();

        for (CrearPedidoRequest.ItemPedidoRequest item : request.getItems()) {
            if (item.getIdProducto() == null || item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new IllegalArgumentException("Producto o cantidad inválida");
            }

            Map<String, Object> producto = jdbcTemplate.queryForMap("""
                    SELECT id_producto, nombre, precio, stock, activo
                    FROM productos
                    WHERE id_producto = ?
                    """, item.getIdProducto());

            Boolean activo = convertirBoolean(producto.get("activo"));

            if (!activo) {
                throw new IllegalArgumentException("El producto " + producto.get("nombre") + " no está disponible");
            }

            Integer stock = ((Number) producto.get("stock")).intValue();

            if (stock < item.getCantidad()) {
                throw new IllegalArgumentException(
                        "Stock insuficiente para " + producto.get("nombre") + ". Disponible: " + stock
                );
            }

            BigDecimal precio = (BigDecimal) producto.get("precio");
            BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(item.getCantidad()));

            total = total.add(subtotal);

            itemsCalculados.add(new ItemCalculado(
                    ((Number) producto.get("id_producto")).longValue(),
                    producto.get("nombre").toString(),
                    item.getCantidad(),
                    precio,
                    subtotal
            ));
        }

        Long idPedido = insertarPedido(idUsuario, total);

        for (ItemCalculado item : itemsCalculados) {
            insertarDetallePedido(idPedido, item);
            descontarStock(item.idProducto(), item.cantidad());
        }

        return obtenerPedidoPorId(idPedido);
    }

    @Override
    public List<PedidoDTO> misPedidos(String emailUsuario) {
        Integer idUsuario = obtenerIdUsuario(emailUsuario);

        List<Map<String, Object>> pedidos = jdbcTemplate.queryForList("""
                SELECT id_pedido, fecha, total, estado
                FROM pedidos
                WHERE id_usuario = ?
                ORDER BY fecha DESC, id_pedido DESC
                """, idUsuario);

        List<PedidoDTO> resultado = new ArrayList<>();

        for (Map<String, Object> p : pedidos) {
            Long idPedido = ((Number) p.get("id_pedido")).longValue();

            resultado.add(new PedidoDTO(
                    idPedido,
                    convertirFecha(p.get("fecha")),
                    (BigDecimal) p.get("total"),
                    p.get("estado") == null ? "PENDIENTE" : p.get("estado").toString(),
                    obtenerDetalles(idPedido)
            ));
        }

        return resultado;
    }

    private PedidoDTO obtenerPedidoPorId(Long idPedido) {
        Map<String, Object> p = jdbcTemplate.queryForMap("""
                SELECT id_pedido, fecha, total, estado
                FROM pedidos
                WHERE id_pedido = ?
                """, idPedido);

        return new PedidoDTO(
                idPedido,
                convertirFecha(p.get("fecha")),
                (BigDecimal) p.get("total"),
                p.get("estado") == null ? "PENDIENTE" : p.get("estado").toString(),
                obtenerDetalles(idPedido)
        );
    }

    private List<DetallePedidoDTO> obtenerDetalles(Long idPedido) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    pd.id_producto,
                    p.nombre,
                    pd.cantidad,
                    pd.precio,
                    (pd.cantidad * pd.precio) AS subtotal
                FROM pedido_detalles pd
                JOIN productos p ON p.id_producto = pd.id_producto
                WHERE pd.id_pedido = ?
                ORDER BY pd.id_detalle ASC
                """, idPedido);

        List<DetallePedidoDTO> detalles = new ArrayList<>();

        for (Map<String, Object> r : rows) {
            detalles.add(new DetallePedidoDTO(
                    ((Number) r.get("id_producto")).longValue(),
                    r.get("nombre").toString(),
                    ((Number) r.get("cantidad")).intValue(),
                    (BigDecimal) r.get("precio"),
                    (BigDecimal) r.get("subtotal")
            ));
        }

        return detalles;
    }

    private Long insertarPedido(Integer idUsuario, BigDecimal total) {
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO pedidos (fecha, total, estado, id_usuario)
                    VALUES (CURRENT_TIMESTAMP, ?, 'CONFIRMADO', ?)
                    """, Statement.RETURN_GENERATED_KEYS);

            ps.setBigDecimal(1, total);
            ps.setInt(2, idUsuario);

            return ps;
        }, keyHolder);

        return keyHolder.getKey().longValue();
    }

    private void insertarDetallePedido(Long idPedido, ItemCalculado item) {
        jdbcTemplate.update("""
                INSERT INTO pedido_detalles
                (cantidad, precio, id_pedido, id_producto)
                VALUES (?, ?, ?, ?)
                """,
                item.cantidad(),
                item.precio(),
                idPedido,
                item.idProducto()
        );
    }

    private void descontarStock(Long idProducto, Integer cantidad) {
        int actualizados = jdbcTemplate.update("""
                UPDATE productos
                SET stock = stock - ?
                WHERE id_producto = ?
                  AND stock >= ?
                """,
                cantidad,
                idProducto,
                cantidad
        );

        if (actualizados == 0) {
            throw new IllegalStateException("No se pudo actualizar el stock del producto " + idProducto);
        }
    }

    private Integer obtenerIdUsuario(String email) {
        return jdbcTemplate.queryForObject("""
                SELECT id_usuario
                FROM usuarios
                WHERE email = ?
                """, Integer.class, email);
    }

    private LocalDateTime convertirFecha(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }

        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().atStartOfDay();
        }

        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }

        return LocalDateTime.parse(value.toString().replace(" ", "T"));
    }

    private Boolean convertirBoolean(Object value) {
        if (value == null) {
            return false;
        }

        if (value instanceof Boolean bool) {
            return bool;
        }

        if (value instanceof Number number) {
            return number.intValue() == 1;
        }

        return Boolean.parseBoolean(value.toString());
    }

    private record ItemCalculado(
            Long idProducto,
            String nombre,
            Integer cantidad,
            BigDecimal precio,
            BigDecimal subtotal
    ) {
    }
} 