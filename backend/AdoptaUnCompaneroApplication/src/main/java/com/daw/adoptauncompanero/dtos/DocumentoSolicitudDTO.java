package com.daw.adoptauncompanero.dtos;

import java.time.LocalDateTime;

public class DocumentoSolicitudDTO {

    private Integer idSolicitud;
    private String nombreUsuario;
    private String emailUsuario;
    private String nombreAnimal;
    private boolean pdfEnviado;
    private LocalDateTime fechaEnvioPdf;
    private boolean pdfFirmadoRecibido;
    private LocalDateTime fechaSubidaFirmado;

    public DocumentoSolicitudDTO() {
    }

    public DocumentoSolicitudDTO(
            Integer idSolicitud,
            String nombreUsuario,
            String emailUsuario,
            String nombreAnimal,
            boolean pdfEnviado,
            LocalDateTime fechaEnvioPdf,
            boolean pdfFirmadoRecibido,
            LocalDateTime fechaSubidaFirmado
    ) {
        this.idSolicitud = idSolicitud;
        this.nombreUsuario = nombreUsuario;
        this.emailUsuario = emailUsuario;
        this.nombreAnimal = nombreAnimal;
        this.pdfEnviado = pdfEnviado;
        this.fechaEnvioPdf = fechaEnvioPdf;
        this.pdfFirmadoRecibido = pdfFirmadoRecibido;
        this.fechaSubidaFirmado = fechaSubidaFirmado;
    }

    public Integer getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(Integer idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getEmailUsuario() {
        return emailUsuario;
    }

    public void setEmailUsuario(String emailUsuario) {
        this.emailUsuario = emailUsuario;
    }

    public String getNombreAnimal() {
        return nombreAnimal;
    }

    public void setNombreAnimal(String nombreAnimal) {
        this.nombreAnimal = nombreAnimal;
    }

    public boolean isPdfEnviado() {
        return pdfEnviado;
    }

    public void setPdfEnviado(boolean pdfEnviado) {
        this.pdfEnviado = pdfEnviado;
    }

    public LocalDateTime getFechaEnvioPdf() {
        return fechaEnvioPdf;
    }

    public void setFechaEnvioPdf(LocalDateTime fechaEnvioPdf) {
        this.fechaEnvioPdf = fechaEnvioPdf;
    }

    public boolean isPdfFirmadoRecibido() {
        return pdfFirmadoRecibido;
    }

    public void setPdfFirmadoRecibido(boolean pdfFirmadoRecibido) {
        this.pdfFirmadoRecibido = pdfFirmadoRecibido;
    }

    public LocalDateTime getFechaSubidaFirmado() {
        return fechaSubidaFirmado;
    }

    public void setFechaSubidaFirmado(LocalDateTime fechaSubidaFirmado) {
        this.fechaSubidaFirmado = fechaSubidaFirmado;
    }
}