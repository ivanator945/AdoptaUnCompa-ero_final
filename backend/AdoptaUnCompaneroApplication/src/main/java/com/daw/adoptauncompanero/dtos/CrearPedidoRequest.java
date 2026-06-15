package com.daw.adoptauncompanero.dtos;

import java.util.List;

public class CrearPedidoRequest {

    private List<ItemPedidoRequest> items;

    public List<ItemPedidoRequest> getItems() {
        return items;
    }

    public void setItems(List<ItemPedidoRequest> items) {
        this.items = items;
    }

    public static class ItemPedidoRequest {

        private Long idProducto;
        private Integer cantidad;

        public Long getIdProducto() {
            return idProducto;
        }

        public void setIdProducto(Long idProducto) {
            this.idProducto = idProducto;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public void setCantidad(Integer cantidad) {
            this.cantidad = cantidad;
        }
    }
}