package com.daw.adoptauncompanero.entities;

import java.math.BigDecimal;

import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "lineas_pedido")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineaPedidoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_linea")
    private Long idLinea;

    @ManyToOne
    @JoinColumn(name = "id_pedido")
    private PedidoEntity pedido;

    @ManyToOne
    @JoinColumn(name = "id_producto")
    private ProductoEntity producto;

    private Integer cantidad;

    @Column(name = "precio_unitario")
    private BigDecimal precioUnitario;

    private BigDecimal subtotal;

	public static Object builder() {
		// TODO Auto-generated method stub
		return null;
	}

	public void setPedido(PedidoEntity guardado) {
		// TODO Auto-generated method stub
		
	}

	public void setProducto(ProductoEntity producto2) {
		// TODO Auto-generated method stub
		
	}

	public void setCantidad(int cantidad2) {
		// TODO Auto-generated method stub
		
	}

	public void setPrecioUnitario(BigDecimal precio) {
		// TODO Auto-generated method stub
		
	}

	public void setSubtotal(BigDecimal subtotal2) {
		// TODO Auto-generated method stub
		
	}
}