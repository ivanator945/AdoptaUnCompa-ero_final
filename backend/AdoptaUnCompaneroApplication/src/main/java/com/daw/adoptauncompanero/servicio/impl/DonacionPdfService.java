package com.daw.adoptauncompanero.servicio.impl;

import java.io.ByteArrayOutputStream;

import org.springframework.stereotype.Service;

import com.daw.adoptauncompanero.entities.DonacionEntity;
import com.itextpdf.text.Document;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;

@Service
public class DonacionPdfService {

    public byte[] generarPdfDonacion(DonacionEntity donacion) {

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter.getInstance(document, baos);

            document.open();

            // Configuración del título
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
            document.add(new Paragraph("COMPROBANTE DE DONACIÓN", titulo));
            document.add(new Paragraph(" "));

            // Datos de la donación
            document.add(new Paragraph("Estado: PENDIENTE DE PAGO"));
            document.add(new Paragraph("Cantidad: " + donacion.getCantidad() + " €"));
            document.add(new Paragraph("Método de pago: " + donacion.getMetodoPago()));
            document.add(new Paragraph("Usuario: " + donacion.getUsuario().getNombre()));
            document.add(new Paragraph("Correo: " + donacion.getUsuario().getEmail()));
            document.add(new Paragraph(" "));

            // Instrucciones para el usuario
            document.add(new Paragraph("INSTRUCCIONES DE PAGO"));
            document.add(new Paragraph("- Bizum: 654321987"));
            document.add(new Paragraph("- Wallet: wallet@adopta.com"));
            document.add(new Paragraph("- Concepto: DONACION-" + donacion.getIdDonacion()));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Gracias por colaborar con AdoptaUnCompañero"));

            document.close();

            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error generando PDF de donación", e);
        }
    }
}