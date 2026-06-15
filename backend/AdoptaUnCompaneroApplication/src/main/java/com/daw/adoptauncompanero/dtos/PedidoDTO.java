package com.daw.adoptauncompanero.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PedidoDTO {

    private Long idPedido;
    private LocalDateTime fecha;
    private BigDecimal total;
    private String estado;

    /*
     * Para mostrar pedidos ya creados.
     */
    private List<DetallePedidoDTO> detalles = new ArrayList<>();

    /*
     * Para crear pedidos desde el frontend.
     * El frontend mandará productos con idProducto y cantidad.
     */
    private List<LineaPedidoDTO> productos = new ArrayList<>();

    public PedidoDTO() {
    }

    public PedidoDTO(
            Long idPedido,
            LocalDateTime fecha,
            BigDecimal total,
            String estado,
            List<DetallePedidoDTO> detalles
    ) {
        this.idPedido = idPedido;
        this.fecha = fecha;
        this.total = total;
        this.estado = estado;
        this.detalles = detalles == null ? new ArrayList<>() : detalles;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(Long idPedido) {
        this.idPedido = idPedido;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public List<DetallePedidoDTO> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<DetallePedidoDTO> detalles) {
        this.detalles = detalles == null ? new ArrayList<>() : detalles;
    }

    public List<LineaPedidoDTO> getProductos() {
        return productos == null ? new ArrayList<>() : productos;
    }

    public void setProductos(List<LineaPedidoDTO> productos) {
        this.productos = productos == null ? new ArrayList<>() : productos;
    }
}