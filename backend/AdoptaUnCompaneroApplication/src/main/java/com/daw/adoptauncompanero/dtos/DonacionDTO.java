package com.daw.adoptauncompanero.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DonacionDTO {

    private Long id;
    private BigDecimal cantidad;
    private String metodoPago;
    private String mensaje;
    private LocalDateTime fecha;
    private String estado;
    private String nombreUsuario;
    private String emailUsuario;

    public DonacionDTO() {
    }

    public DonacionDTO(
            Long id,
            BigDecimal cantidad,
            String metodoPago,
            String mensaje,
            LocalDateTime fecha,
            String nombreUsuario,
            String emailUsuario
    ) {
        this.id = id;
        this.cantidad = cantidad;
        this.metodoPago = metodoPago;
        this.mensaje = mensaje;
        this.fecha = fecha;
        this.estado = "COMPLETADA";
        this.nombreUsuario = nombreUsuario;
        this.emailUsuario = emailUsuario;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public String getMensaje() {
        return mensaje;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getEstado() {
        return estado;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getEmailUsuario() {
        return emailUsuario;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public void setEmailUsuario(String emailUsuario) {
        this.emailUsuario = emailUsuario;
    }
}