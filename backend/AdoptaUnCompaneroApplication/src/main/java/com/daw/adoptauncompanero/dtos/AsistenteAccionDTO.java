package com.daw.adoptauncompanero.dtos;

public class AsistenteAccionDTO {

    private String tipo;
    private String texto;
    private String ruta;
    private String metodo;
    private String endpoint;

    public AsistenteAccionDTO() {
    }

    public AsistenteAccionDTO(
            String tipo,
            String texto,
            String ruta,
            String metodo,
            String endpoint
    ) {
        this.tipo = tipo;
        this.texto = texto;
        this.ruta = ruta;
        this.metodo = metodo;
        this.endpoint = endpoint;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public String getRuta() {
        return ruta;
    }

    public void setRuta(String ruta) {
        this.ruta = ruta;
    }

    public String getMetodo() {
        return metodo;
    }

    public void setMetodo(String metodo) {
        this.metodo = metodo;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }
}