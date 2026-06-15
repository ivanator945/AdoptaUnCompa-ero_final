package com.daw.adoptauncompanero.dtos;

import java.util.List;
import java.util.Map;

public class AsistenteMensajeResponse {

    private Long idConversacion;
    private String respuesta;
    private String intencion;
    private Map<String, Object> contexto;
    private List<AsistenteAccionDTO> acciones;

    public AsistenteMensajeResponse() {
    }

    public AsistenteMensajeResponse(
            Long idConversacion,
            String respuesta,
            String intencion,
            Map<String, Object> contexto,
            List<AsistenteAccionDTO> acciones
    ) {
        this.idConversacion = idConversacion;
        this.respuesta = respuesta;
        this.intencion = intencion;
        this.contexto = contexto;
        this.acciones = acciones;
    }

    public Long getIdConversacion() {
        return idConversacion;
    }

    public void setIdConversacion(Long idConversacion) {
        this.idConversacion = idConversacion;
    }

    public String getRespuesta() {
        return respuesta;
    }

    public void setRespuesta(String respuesta) {
        this.respuesta = respuesta;
    }

    public String getIntencion() {
        return intencion;
    }

    public void setIntencion(String intencion) {
        this.intencion = intencion;
    }

    public Map<String, Object> getContexto() {
        return contexto;
    }

    public void setContexto(Map<String, Object> contexto) {
        this.contexto = contexto;
    }

    public List<AsistenteAccionDTO> getAcciones() {
        return acciones;
    }

    public void setAcciones(List<AsistenteAccionDTO> acciones) {
        this.acciones = acciones;
    }
}