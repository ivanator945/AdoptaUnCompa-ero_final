package com.daw.adoptauncompanero.servicio.interfaces;

public interface EmailService {

    void enviarEmailSimple(
            String para,
            String asunto,
            String cuerpo
    );

    void enviarEmailHtml(
            String para,
            String asunto,
            String htmlCuerpo
    );

    void notificarCambioEstadoSolicitud(
            String para,
            String nombreUsuario,
            String nombreAnimal,
            String estadoAnterior,
            String estadoNuevo,
            String comentario
    );

    void notificarCitaProgramada(
            String para,
            String nombreUsuario,
            String nombreAnimal,
            String fechaCita,
            String observaciones
    );

    void enviarPdfDonacion(
            String destino,
            byte[] pdf,
            String metodo,
            Double cantidad
    );

    void enviarPdfSolicitud(
            String destino,
            byte[] pdf,
            String nombreAnimal
    );

    void enviarPdfSolicitudParaFirma(
            String destino,
            String nombreUsuario,
            String nombreAnimal,
            byte[] pdf
    );

    void enviarJustificanteDonacion(
            String destino,
            String nombreUsuario,
            Double cantidad,
            String metodoPago,
            String mensajeSolidario,
            byte[] pdf
    );
    void enviarPdfCitaVeterinaria(
            String destino,
            String nombreUsuario,
            String nombreMascota,
            String nombreEspecialista,
            String fechaCita,
            String motivoConsulta,
            byte[] pdf
    );

    void enviarPdfCancelacionCitaVeterinaria(
            String destino,
            String nombreDestinatario,
            String nombreMascota,
            String nombreEspecialista,
            String fechaCita,
            String motivoCancelacion,
            byte[] pdf
    );

}