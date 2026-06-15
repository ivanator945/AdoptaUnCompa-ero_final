package com.daw.adoptauncompanero.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;

@Entity
@Table(name = "pedidos")
public class PedidoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Long idPedido;

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private UsuarioEntity usuario;

    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    private EstadoPedido estado;

    private BigDecimal total;

    @Column(name = "metodo_pago")
    private String metodoPago;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LineaPedidoEntity> lineas = new ArrayList<>();

    // Constructor Vacío
    public PedidoEntity() {}

    // Constructor con todos los campos (Para simular el Builder)
    public PedidoEntity(Long idPedido, UsuarioEntity usuario, LocalDateTime fecha, EstadoPedido estado, BigDecimal total, String metodoPago, List<LineaPedidoEntity> lineas) {
        this.idPedido = idPedido;
        this.usuario = usuario;
        this.fecha = fecha;
        this.estado = estado;
        this.total = total;
        this.metodoPago = metodoPago;
        this.lineas = lineas;
    }

    public static PedidoEntityBuilder builder() {
        return new PedidoEntityBuilder();
    }

    // --- GETTERS Y SETTERS MANUALES ---
    public Long getIdPedido() { return idPedido; }
    public void setIdPedido(Long idPedido) { this.idPedido = idPedido; }

    public UsuarioEntity getUsuario() { return usuario; }
    public void setUsuario(UsuarioEntity usuario) { this.usuario = usuario; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public EstadoPedido getEstado() { return estado; }
    public void setEstado(EstadoPedido estado) { this.estado = estado; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public List<LineaPedidoEntity> getLineas() { return lineas; }
    public void setLineas(List<LineaPedidoEntity> lineas) { this.lineas = lineas; }

    // Clase interna Builder auxiliar para no romper el código anterior
    public static class PedidoEntityBuilder {
        private UsuarioEntity usuario;
        private LocalDateTime fecha;
        private EstadoPedido estado;
        private String metodoPago;
        private BigDecimal total;

        public PedidoEntityBuilder usuario(UsuarioEntity usuario) { this.usuario = usuario; return this; }
        public PedidoEntityBuilder fecha(LocalDateTime fecha) { this.fecha = fecha; return this; }
        public PedidoEntityBuilder estado(EstadoPedido estado) { this.estado = estado; return this; }
        public PedidoEntityBuilder metodoPago(String metodoPago) { this.metodoPago = metodoPago; return this; }
        public PedidoEntityBuilder total(BigDecimal total) { this.total = total; return this; }
        public PedidoEntity build() {
            return new PedidoEntity(null, usuario, fecha, estado, total, metodoPago, new ArrayList<>());
        }
    }
}